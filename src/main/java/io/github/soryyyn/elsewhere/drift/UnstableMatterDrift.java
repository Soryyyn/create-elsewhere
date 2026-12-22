package io.github.soryyyn.elsewhere.drift;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.kinetics.deployer.DeployerPlayer;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.mixin.AbstractArrowAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * How entities move through Blocks of Unstable Matter: at the speed they came in with, without gravity, drag or steering, bouncing
 * off what is solid.
 *
 * <p>An entity's own tick still runs, but its moves are replaced by the course it holds ({@link State#course}), and that
 * course is its speed again afterwards. So whatever changes its speed between two ticks (a fan, a hit, an explosion)
 * counts, and what it does itself doesn't. It runs where the entity is simulated. A player is on both sides: their own
 * client moves them, and the server has to know their speed, since it sends it to them with every hit.
 */
public final class UnstableMatterDrift {
    /** Slower than this, an entity has no direction worth keeping. */
    private static final double STILL = 0.01;
    /** The pull of gravity on an entity that stands on the ground. */
    private static final double RESTING = 0.1;
    private static final double TOUCHING = 1.0E-3;
    private static final double WAY_OUT_STEP = 0.125;
    private static final int WAY_OUT_BLOCKS = 32;
    /** Of ways equally short the first is taken: over the top one only falls back in. */
    private static final List<Direction> WAYS_OUT = List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST,
        Direction.EAST, Direction.DOWN, Direction.UP);

    private UnstableMatterDrift() {
    }

    public static final class State {
        private boolean ticking;
        private boolean inside;
        /** The speed it holds in this tick, or null outside Unstable Matter. */
        private @Nullable Vec3 course;
        private Vec3 lastSeen = Vec3.ZERO;
    }

    private static State of(Entity entity) {
        return ((Drifter) entity).create_elsewhere$drift();
    }

    /** Around the tick of an entity that rides nothing. */
    public static void tick(Entity entity, Runnable tick) {
        if (entity instanceof ServerPlayer)
            tick.run();
        else
            drift(entity, tick);
    }

    /** Around the server's own move of a player ({@code doTick}). */
    public static void tickPlayer(ServerPlayer player, Runnable tick) {
        State state = of(player);
        Vec3 seen = player.getKnownMovement();
        // not right after a bounce, which cuts one move short, nor after a hit, which the client doesn't know of yet
        if (!player.syncVelocity && seen.distanceToSqr(state.lastSeen) < STILL * STILL && isIn(player))
            player.setDeltaMovement(seen);
        state.lastSeen = seen;
        drift(player, tick);
    }

    private static void drift(Entity entity, Runnable tick) {
        State state = of(entity);
        if (!drifts(entity)) {
            state.inside = false;
            tick.run();
            return;
        }
        boolean was = isIn(entity);
        if (entity.canSimulateMovement()) {
            Vec3 before = entity.getDeltaMovement();
            state.course = was ? course(entity, before) : null;
            state.ticking = true;
            try {
                tick.run();
                // most projectiles don't move through Entity.move, which catches the others as they enter
                if (state.course == null && entity instanceof Projectile && drifts(entity) && isIn(entity))
                    state.course = before;
                if (state.course != null)
                    entity.setDeltaMovement(state.course);
            } finally {
                state.ticking = false;
                state.course = null;
            }
        } else {
            tick.run();
        }
        if (entity.isRemoved())
            return;
        boolean now = drifts(entity) && isIn(entity);
        if (was || now)
            entity.resetFallDistance();
        // loaded or thrown in there, it didn't come in
        if (now != state.inside && entity.tickCount > 1)
            sound(entity, now ? SoundEvents.AMBIENT_UNDERWATER_ENTER : SoundEvents.AMBIENT_UNDERWATER_EXIT, 0.25F, 0.5F);
        state.inside = now;
    }

    private static boolean drifts(Entity entity) {
        if (entity.noPhysics || entity.isRemoved() || entity.isSpectator() || entity.isPassenger())
            return false;
        return switch (entity) {
            case Player player -> !player.getAbilities().flying;
            case AbstractMinecart cart -> !cart.isOnRails();
            case AbstractArrow arrow -> !((AbstractArrowAccessor) arrow).create_elsewhere$isInGround();
            // a hook hangs on its rod, the others are moved or held by something else
            case FishingHook hook -> false;
            case AbstractContraptionEntity contraption -> false;
            case BlockAttachedEntity attached -> false;
            // as big as all that it glues
            case SuperGlueEntity glue -> false;
            default -> true;
        };
    }

    public static boolean isIn(Entity entity) {
        return isIn(entity.level(), entity.getBoundingBox());
    }

    private static boolean isIn(Level level, AABB box) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int maxX = Mth.floor(box.maxX - TOUCHING), maxY = Mth.floor(box.maxY - TOUCHING),
            maxZ = Mth.floor(box.maxZ - TOUCHING);
        for (int x = Mth.floor(box.minX + TOUCHING); x <= maxX; x++)
            for (int y = Mth.floor(box.minY + TOUCHING); y <= maxY; y++)
                for (int z = Mth.floor(box.minZ + TOUCHING); z <= maxZ; z++)
                    if (level.getBlockState(pos.set(x, y, z)).is(ElsewhereBlocks.BLOCK_OF_UNSTABLE_MATTER))
                        return true;
        return false;
    }

    public static boolean isIn(BlockGetter level, Vec3 point) {
        return level.getBlockState(BlockPos.containing(point)).is(ElsewhereBlocks.BLOCK_OF_UNSTABLE_MATTER);
    }

    /** Whether a look from {@code eyes} goes through {@code state}. A Deployer's starts in the block that it works on. */
    public static boolean reachesThrough(BlockState state, BlockGetter level, Vec3 eyes, CollisionContext looking) {
        return state.is(ElsewhereBlocks.BLOCK_OF_UNSTABLE_MATTER) && looking instanceof EntityCollisionContext context
            && context.getEntity() != null && !(context.getEntity() instanceof DeployerPlayer) && isIn(level, eyes);
    }

    /** The speed and direction an entity inside Unstable Matter moves with next. */
    private static Vec3 course(Entity entity, Vec3 speed) {
        double slowest = ElsewhereConfig.UNSTABLE_MATTER_BLOCK_MIN_SPEED;
        if (entity instanceof Player player && player.isShiftKeyDown()) {
            Direction out = wayOut(entity);
            // walled in they hold still, or they couldn't mine: a block is out of reach again before it breaks
            return out == null ? Vec3.ZERO : out.getUnitVec3().scale(slowest);
        }
        Vec3 course = resting(entity, speed) ? new Vec3(speed.x, 0, speed.z) : speed;
        double length = course.length();
        if (length >= slowest)
            return course;
        if (length > STILL)
            return course.scale(slowest / length);
        Direction out = wayOut(entity);
        return out == null ? Vec3.ZERO : out.getUnitVec3().scale(slowest);
    }

    private static boolean resting(Entity entity, Vec3 speed) {
        return entity.onGround() && speed.y < 0 && speed.y > -RESTING;
    }

    /** The shortest way out of the Unstable Matter that nothing solid is in, or null. */
    private static @Nullable Direction wayOut(Entity entity) {
        Level level = entity.level();
        AABB body = entity.getBoundingBox().deflate(TOUCHING);
        Direction best = null;
        double shortest = WAY_OUT_BLOCKS;
        for (Direction direction : WAYS_OUT)
            for (double way = WAY_OUT_STEP; way < shortest; way += WAY_OUT_STEP) {
                AABB there = body.move(direction.getUnitVec3().scale(way));
                if (!level.hasChunkAt(BlockPos.containing(there.getCenter())) || !level.noBlockCollision(entity, there))
                    break;
                if (!isIn(level, there)) {
                    best = direction;
                    shortest = way;
                }
            }
        return best;
    }

    /** What an entity really moves by when it wants to move by {@code wanted}. */
    public static Vec3 moving(Entity entity, MoverType mover, Vec3 wanted) {
        Vec3 course = of(entity).course;
        return course != null && isOwn(mover) ? course : wanted;
    }

    public static boolean isDrifting(Entity entity) {
        return of(entity).course != null;
    }

    private static boolean isOwn(MoverType mover) {
        return mover == MoverType.SELF || mover == MoverType.PLAYER;
    }

    /** After a move: catches an entity that just came in, and bounces it off what stopped it. */
    public static void moved(Entity entity, MoverType mover, Vec3 wanted, Vec3 moved) {
        State state = of(entity);
        // projectiles find what they hit on their own (bounceOff), rockets besides moving this way
        if (!state.ticking || entity instanceof Projectile || !isOwn(mover) || state.course == null && !isIn(entity))
            return;
        if (state.course == null && resting(entity, wanted)) {
            wanted = new Vec3(wanted.x, 0, wanted.z);
            moved = new Vec3(moved.x, 0, moved.z);
        }
        boolean x = stopped(wanted.x, moved.x), y = stopped(wanted.y, moved.y), z = stopped(wanted.z, moved.z);
        state.course = new Vec3(x ? -wanted.x : wanted.x, y ? -wanted.y : wanted.y, z ? -wanted.z : wanted.z);
        if (y)
            entity.setOnGround(false);
        if (x || y || z)
            bounced(entity, state.course);
    }

    private static boolean stopped(double wanted, double moved) {
        return Math.abs(moved) < Math.abs(wanted) - Mth.EPSILON;
    }

    /** Whether a projectile that hit a block bounced off it, because it is in Unstable Matter there. */
    public static boolean bounceOff(Projectile projectile, BlockHitResult hit) {
        State state = of(projectile);
        if (!state.ticking || hit.isWorldBorderHit())
            return false;
        Vec3 normal = hit.getDirection().getUnitVec3();
        Vec3 off = hit.getLocation().add(normal.scale(0.01));
        if (!isIn(projectile.level(), off)) {
            state.course = null;
            return false;
        }
        Vec3 speed = state.course != null ? state.course : projectile.getDeltaMovement();
        state.course = speed.subtract(normal.scale(2 * speed.dot(normal)));
        projectile.setPos(off);
        projectile.setDeltaMovement(state.course);
        bounced(projectile, state.course);
        return true;
    }

    /** A shield, a breeze or a hit that did no harm turned it around. */
    public static void deflected(Projectile projectile) {
        State state = of(projectile);
        if (state.course != null)
            state.course = projectile.getDeltaMovement();
    }

    private static void bounced(Entity entity, Vec3 course) {
        entity.needsSync = true;
        sound(entity, SoundEvents.WOOL_FALL, (float) Math.min(1, course.length()) * 0.5F, 0.5F);
    }

    /** The server plays it for everyone but the entity itself, whose player hears it from their own client. */
    private static void sound(Entity entity, SoundEvent sound, float volume, float pitch) {
        Level level = entity.level();
        if (!level.isClientSide() || entity instanceof Player player && player.isLocalPlayer())
            level.playSound(entity instanceof Player player ? player : null, entity.getX(), entity.getY(), entity.getZ(),
                sound, entity.getSoundSource(), volume, pitch);
    }

    /** Whether an entity that just moved by {@code down} vertically fell through Unstable Matter, so that its fall starts anew. */
    public static boolean breaksFall(Entity entity, double down) {
        return (down < 0 || entity.fallDistance > 0) && drifts(entity)
            && isIn(entity.level(), entity.getBoundingBox().expandTowards(0, -down, 0));
    }
}
