package io.github.soryyyn.elsewhere.flight;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import org.jspecify.annotations.Nullable;

/**
 * A drone taking off from or landing at a port or player, with the stack it carries hanging below it. Only for show: it
 * has no AI, can't be hurt, isn't saved, and {@link DroneFlights} moves it along a {@link FlightPath} every tick. It
 * goes away by itself as soon as nothing moves it anymore.
 * <p>
 * The client flies it along the same path itself, between the server's updates: it turns towards where it flies,
 * banks into curves and tips its nose up as it climbs, the stack swings below it, its clockwork ticks, and it leaves a
 * trail (Gloam drips; flames to or from the Nether, purple sparkles to or from the End; a portal swirl where it leaves for
 * or comes from another dimension).
 */
public class GloamDrone extends Bee {
    private static final EntityDataAccessor<ItemStack> CARGO =
        SynchedEntityData.defineId(GloamDrone.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<FlightPath> PATH =
        SynchedEntityData.defineId(GloamDrone.class, FlightPath.SERIALIZER);
    private static final float MAX_SWING = 0.7f;
    /**
     * How many ticks before a block the drone starts turning to Gloam, and how many before it is all Gloam; how many
     * after it stays all Gloam, and how long it then takes to set again.
     */
    private static final int MELT_TICKS = 16, MELTED_BEFORE = 6, MELTED_AFTER = 12, SET_TICKS = 16;
    /**
     * In front of the player: how far they walk from where they stood when it came to rest before it follows (looking
     * round never moves it, so it holds still to be clicked), and how much of the rest of the way it goes a tick. It
     * trails behind a walking player and catches up slowly, so it never sticks to their view.
     */
    private static final double FOLLOW_WALK = 1.5, FOLLOW_RATE = 0.05;
    /**
     * How much of the way to where the player looks a drone turns its spot a tick: flying to them, and following once
     * they walked off. A glance round barely moves it.
     */
    private static final float FOLLOW_TURN = 0.04f;
    /** How close to its spot a drone comes to rest. */
    private static final double REST_GAP = 0.08;
    /** A drone given a new place (another curve) goes there, without the slack, this much of the way a tick. */
    private static final double SETTLE_RATE = 0.1;
    /** How much of the jump to a new path (from where it was drawn) is still left after each tick. */
    private static final double CARRY_KEEP = 0.85;

    private long drivenAt;

    // client only: how it's drawn, now and a tick ago
    private boolean placed;
    private float roll, rollO, pitch, pitchO;
    /** How big it is drawn: nothing until its path has come, or it would show full size where it was spawned. */
    private float drawScale, drawScaleO;
    private float swingX, swingZ, swingXO, swingZO, swingSpeedX, swingSpeedZ;
    /** Whether it melts through a block: hidden, with a Gloam splash where it goes in and comes out. */
    private boolean inBlock;
    private Vec3 lastPos = Vec3.ZERO;
    /** Going to its place after a new curve, before it rests there. */
    private boolean settling;
    /** Following the player after they walked off, before it rests again. */
    private boolean following;
    /** Where the player stood when it came to rest in front of them; null until it does. */
    private @Nullable Vec3 restFrom;
    /**
     * Which way its spot is from the player it flies to (degrees): where they looked when it set off, turned slowly
     * after them as it comes, then held while it rests and turned again only while it follows. NaN when it flies to no
     * player.
     */
    private float facing = Float.NaN;
    /** How far it moved last tick, on the client (for its buzz). */
    private float flightSpeed;
    /** How much of it is Gloam, 0 to 1: melting through a block. */
    private float gloam, gloamO;
    /** How far it has changed from its path's {@link FlightPath#fromCoat} to its {@link FlightPath#toCoat}. */
    private float coatShift, coatShiftO;
    private int sinceOut = MELTED_AFTER + SET_TICKS;
    /** Where it hovers in front of the player now, without its bob; null while it flies. */
    private @Nullable Vec3 hoverAt;
    /** The path it flew last tick, and how far it is still drawn from where its new one has it (eased away). */
    private @Nullable FlightPath lastPath;
    private Vec3 carry = Vec3.ZERO;
    /** Ticks until the next seeping sound while it melts through a block. */
    private int seep;
    /** Ticks until its clockwork ticks again. */
    private int keyTick;

    public GloamDrone(EntityType<? extends GloamDrone> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setPermanentlyInvulnerable(true);
        setPersistenceRequired();
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CARGO, ItemStack.EMPTY);
        builder.define(PATH, FlightPath.NONE);
    }

    /** The path it flies, or null before it has one. */
    public @Nullable FlightPath path() {
        FlightPath path = entityData.get(PATH);
        return path.isEmpty() ? null : path;
    }

    public ItemStack cargo() {
        return entityData.get(CARGO);
    }

    public void setCargo(ItemStack cargo) {
        entityData.set(CARGO, cargo.copy());
    }

    /** Flies the drone along {@code path} (on the server): to where it is on it now, facing where it's going. */
    public void fly(FlightPath path, long gameTime) {
        if (!path.equals(entityData.get(PATH)))
            entityData.set(PATH, path);
        float t = path.progress(level().getGameTime(), 0);
        Vec3 pos = path.at(level(), t);
        Vec3 delta = path.at(level(), Math.min(1, t + 1f / Math.max(1, path.duration()))).subtract(pos);
        if (delta.horizontalDistanceSqr() > 1.0E-4) {
            float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
        setPos(pos);
        setDeltaMovement(Vec3.ZERO);
        drivenAt = gameTime;
    }

    @Override
    public void tick() {
        super.tick();
        noPhysics = true;
        if (!level().isClientSide()) {
            if (level().getGameTime() - drivenAt > 5)
                discard();
        } else
            flyOnClient();
    }

    /** The client's own flight along the path: smooth whatever the server sends, and with all the show. */
    private void flyOnClient() {
        FlightPath path = path();
        if (path == null)
            return;
        Level level = level();
        float step = 1f / Math.max(1, path.duration());
        float t = path.progress(level.getGameTime(), 0);
        Entity followed = path.follow() >= 0 ? level.getEntity(path.follow()) : null;
        if (followed == null)
            facing = Float.NaN;
        else if (Float.isNaN(facing))
            facing = followed.getYRot();
        else if (!path.hovering(t) || following)
            facing = Mth.rotLerp(FOLLOW_TURN, facing, followed.getYRot());
        Vec3 pos = path.at(level, t, facing);
        // a new path (it waits, or turns home from the player): it glides over from where it was drawn, no jump
        if (!path.equals(lastPath)) {
            if (placed && lastPath != null && lastPos.distanceToSqr(pos) < 6 * 6)
                carry = lastPos.subtract(pos);
            lastPath = path;
            settling = true;
        }
        if (path.hovering(t)) {
            // in front of the player: it goes to its spot, in front of where they looked as it came, and rests there
            // while they look round (so it can be clicked); once they walk off it follows lazily, trailing behind
            Entity player = followed;
            if (!settling && !following && player != null
                && (restFrom == null || player.position().distanceToSqr(restFrom) > FOLLOW_WALK * FOLLOW_WALK))
                following = true;
            Vec3 spot = path.end(level, facing);
            if (hoverAt == null)
                hoverAt = placed ? lastPos : spot;
            // it goes on from where it hovers: nothing to glide over
            carry = Vec3.ZERO;
            if (settling || following) {
                Vec3 gap = spot.subtract(hoverAt);
                if (gap.length() < REST_GAP) {
                    settling = following = false;
                    restFrom = player != null ? player.position() : null;
                } else
                    hoverAt = hoverAt.add(gap.scale(settling ? SETTLE_RATE : FOLLOW_RATE));
            }
            pos = hoverAt.add(0, path.bob(t), 0);
        } else {
            hoverAt = null;
            restFrom = null;
            following = false;
        }
        Vec3 offset = carry;
        pos = pos.add(offset);
        carry = carry.lengthSqr() > 1.0E-6 ? carry.scale(CARRY_KEEP) : Vec3.ZERO;
        // how it moves: along its path, or (hovering) as it drifts
        Vec3 drift = placed ? pos.subtract(lastPos) : Vec3.ZERO;
        Vec3 before = hoverAt != null ? pos.subtract(drift) : path.at(level, Math.max(0, t - step), facing).add(offset);
        Vec3 after = hoverAt != null ? pos.add(drift) : path.at(level, Math.min(1, t + step), facing).add(offset);
        Vec3 speed = after.subtract(before).scale(0.5);
        Vec3 accel = after.add(before).subtract(pos.scale(2));

        float yaw = placed ? yBodyRot : getYRot();
        float oldYaw = yaw;
        Entity player = path.nearlyHovering(t) ? level.getEntity(path.follow()) : null;
        if (player != null) {
            // hovering in front of the player: it turns to face them
            Vec3 look = player.getEyePosition().subtract(pos);
            yaw = Mth.rotLerp(0.1f, yaw, (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
        } else if (speed.horizontalDistanceSqr() > 0.03 * 0.03)
            yaw = Mth.rotLerp(0.4f, yaw, (float) (Mth.atan2(speed.z, speed.x) * Mth.RAD_TO_DEG) - 90);
        else if (!placed)
            yaw = (float) (Mth.atan2(path.startHeading().z, path.startHeading().x) * Mth.RAD_TO_DEG) - 90;
        float turning = Mth.wrapDegrees(yaw - oldYaw);
        rollO = roll;
        roll += (Mth.clamp(turning * 1.8f, -28, 28) - roll) * 0.25f;
        pitchO = pitch;
        float climb = speed.length() > 0.05
            ? (float) (Mth.atan2(speed.y, speed.horizontalDistance()) * Mth.RAD_TO_DEG) * 0.4f : 0;
        pitch += (Mth.clamp(climb, -22, 22) - pitch) * 0.25f;

        // the stack hangs from the drone: it lags behind when the drone speeds up and swings out in curves
        swingXO = swingX;
        swingZO = swingZ;
        swingSpeedX = (swingSpeedX - (float) accel.x * 5 - swingX * 0.3f) * 0.82f;
        swingSpeedZ = (swingSpeedZ - (float) accel.z * 5 - swingZ * 0.3f) * 0.82f;
        swingX = Mth.clamp(swingX + swingSpeedX, -MAX_SWING, MAX_SWING);
        swingZ = Mth.clamp(swingZ + swingSpeedZ, -MAX_SWING, MAX_SWING);

        // through a block: it turns to Gloam just before, splats onto it and seeps through, and sets back into brass on
        // the other side, leaving a Gloam stain where it went in and where it came out
        boolean inside = FlightSpace.inside(level, pos);
        int meltIn = 0;
        if (!inside)
            for (int ahead = 1; ahead <= MELT_TICKS && t + ahead * step <= 1; ahead++)
                if (FlightSpace.inside(level, path.at(level, t + ahead * step))) {
                    meltIn = ahead;
                    break;
                }
        if (placed && inside != inBlock)
            splash(lastPos, pos, inside);
        if (inBlock && !inside)
            sinceOut = 0;
        // inside: Gloam bubbling softly through the block
        if (placed && inside && --seep <= 0) {
            seep = 4 + getRandom().nextInt(4);
            level.playLocalSound(pos.x, pos.y + 0.3, pos.z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.NEUTRAL,
                0.5f, 0.6f + getRandom().nextFloat() * 0.3f, false);
        }
        // its clockwork ticks as it unwinds, quietly
        if (placed && !inside && !path.hidden(t) && --keyTick <= 0) {
            keyTick = 7;
            level.playLocalSound(pos.x, pos.y + 0.3, pos.z, SoundEvents.COMPARATOR_CLICK, SoundSource.NEUTRAL, 0.1f,
                1.9f + getRandom().nextFloat() * 0.1f, false);
        }
        inBlock = inside;
        flightSpeed = placed ? (float) pos.distanceTo(lastPos) : 0;
        lastPos = pos;
        float melted = inside ? 1
            : meltIn > 0 ? Mth.clamp(1 - (meltIn - MELTED_BEFORE) / (float) (MELT_TICKS - MELTED_BEFORE), 0, 1) : 0;
        melted = Math.max(melted, 1 - Math.max(0, sinceOut - MELTED_AFTER) / (float) SET_TICKS);
        if (sinceOut < MELTED_AFTER + SET_TICKS)
            sinceOut++;
        gloamO = gloam;
        gloam = melted;
        coatShiftO = placed ? coatShift : path.coatShift(t);
        coatShift = path.coatShift(t);
        if (meltIn > 0 && getRandom().nextFloat() < 0.25f)
            drip(pos, 0.12);
        // just lifted out of the Gloam in its port: Gloam runs off it
        if (path.dripping(t) && !path.hidden(t) && getRandom().nextFloat() < 0.5f)
            drip(pos, 0.1);

        drawScaleO = drawScale;
        drawScale = inside ? 0 : path.scale(t);
        if (!inside)
            specks(pos, speed);
        setPos(pos);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        if (!placed) {
            // first tick seen: no sliding in from wherever the entity was spawned
            setOldPosAndRot();
            gloamO = gloam;
            yBodyRotO = yaw;
            yHeadRotO = yaw;
            rollO = roll;
            pitchO = pitch;
            drawScaleO = drawScale;
            placed = true;
        } else {
            yBodyRotO = oldYaw;
            yHeadRotO = oldYaw;
        }
        trail(path, t, pos, speed);
    }

    /** A drop of Gloam falling off the drone's belly, {@code spread} round its middle. */
    private void drip(Vec3 pos, double spread) {
        RandomSource random = getRandom();
        level().addParticle(ElsewhereParticleTypes.GLOAM_BIT, pos.x + random.nextGaussian() * spread, pos.y + 0.08,
            pos.z + random.nextGaussian() * spread, 0, -0.02, 0);
    }

    /** Specks of Gloam, a pixel each, that come off the drone while it is Gloam: more the more of it is. */
    private void specks(Vec3 pos, Vec3 speed) {
        if (gloam < 0.3f || drawScale < 0.3f)
            return;
        RandomSource random = getRandom();
        float count = gloam * drawScale * 1.6f;
        for (int i = 0; i < (int) count + (random.nextFloat() < count % 1 ? 1 : 0); i++) {
            // somewhere on the drone's body, flung off a little and left behind as it flies
            double x = random.nextGaussian() * 0.22, y = 0.25 + random.nextGaussian() * 0.14,
                z = random.nextGaussian() * 0.22;
            level().addParticle(ElsewhereParticleTypes.GLOAM_BIT, pos.x + x * drawScale, pos.y + y * drawScale,
                pos.z + z * drawScale, x * 0.06 - speed.x * 0.15, 0.01 + random.nextFloat() * 0.02 - speed.y * 0.15,
                z * 0.06 - speed.z * 0.15);
        }
    }

    private void trail(FlightPath path, float t, Vec3 pos, Vec3 speed) {
        if (drawScale < 0.2f)
            return;
        Level level = level();
        RandomSource random = getRandom();
        Vec3 behind = pos.add(0, 0.3, 0).subtract(speed.scale(0.6));
        if (random.nextFloat() < 0.04f)
            drip(pos, 0.08);
        if (path.has(FlightPath.FIRE) && random.nextFloat() < 0.8f)
            level.addParticle(ParticleTypes.SMALL_FLAME, behind.x + random.nextGaussian() * 0.12,
                behind.y + random.nextGaussian() * 0.12, behind.z + random.nextGaussian() * 0.12, 0, 0.01, 0);
        if (path.has(FlightPath.GRAVITY)) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, behind.x + random.nextGaussian() * 0.15,
                behind.y + random.nextGaussian() * 0.15, behind.z + random.nextGaussian() * 0.15, 0, 0, 0);
            if (random.nextFloat() < 0.15f)
                level.addParticle(ParticleTypes.END_ROD, behind.x, behind.y, behind.z,
                    random.nextGaussian() * 0.01, random.nextGaussian() * 0.01, random.nextGaussian() * 0.01);
        }
        // a portal opens where it leaves this world, or comes into it: to or from the Nether mostly fire
        if (path.portal(t)) {
            boolean nether = path.fromCoat() == DroneCoat.NETHER || path.toCoat() == DroneCoat.NETHER;
            for (int i = 0; i < (nether ? 2 : 6); i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = 0.6 + random.nextDouble() * 0.5;
                level.addParticle(ParticleTypes.PORTAL, pos.x + Math.cos(angle) * radius, pos.y + 0.3
                    + random.nextGaussian() * 0.3, pos.z + Math.sin(angle) * radius, -Math.cos(angle) * 0.6,
                    0, -Math.sin(angle) * 0.6);
            }
            if (nether)
                fireSwirl(pos, random);
        }
    }

    /** Flames swirling in round the drone, for a portal to or from the Nether, and now and then a pop of lava. */
    private void fireSwirl(Vec3 pos, RandomSource random) {
        Level level = level();
        for (int i = 0; i < 7; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 0.45 + random.nextDouble() * 0.45;
            double x = Math.cos(angle), z = Math.sin(angle);
            // in towards the drone and round it
            double in = 0.03 + random.nextDouble() * 0.03, round = 0.05;
            level.addParticle(i < 5 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, pos.x + x * radius,
                pos.y + 0.3 + random.nextGaussian() * 0.25, pos.z + z * radius, -x * in - z * round,
                0.01 + random.nextDouble() * 0.02, -z * in + x * round);
        }
        if (random.nextFloat() < 0.12f)
            level.addParticle(ParticleTypes.LAVA, pos.x, pos.y + 0.3, pos.z, 0, 0, 0);
    }

    /**
     * A splat of Gloam where the drone goes into a block ({@code in}) or comes out of it, between its feet at
     * {@code from} and at {@code to}: a stain on the block's face and a few drops.
     */
    private void splash(Vec3 from, Vec3 to, boolean in) {
        Level level = level();
        RandomSource random = getRandom();
        Vec3 a = from.add(0, 0.3, 0), b = to.add(0, 0.3, 0);
        // where it crosses the face, looking from outside the block: a little past both points, as the drone counts as
        // in a block as soon as its middle is close to one
        Vec3 outside = in ? a : b, inside = in ? b : a;
        Vec3 way = inside.subtract(outside);
        way = way.lengthSqr() > 1.0E-6 ? way.normalize() : new Vec3(0, -1, 0);
        BlockHitResult hit = level.clip(new ClipContext(outside.subtract(way.scale(0.25)), inside.add(way.scale(0.5)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 at = a.lerp(b, 0.5);
        Vec3 normal = Vec3.ZERO;
        if (hit.getType() == HitResult.Type.BLOCK) {
            at = hit.getLocation();
            normal = hit.getDirection().getUnitVec3();
            stain(hit);
        }
        Vec3 drops = at.add(normal.scale(0.1));
        for (int i = 0; i < 6; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.5 + 0.3, random.nextGaussian())
                .normalize().scale(0.04 + random.nextFloat() * 0.06).add(normal.scale(0.05));
            level.addParticle(ElsewhereParticleTypes.GLOAM_SPLAT, drops.x, drops.y, drops.z, out.x, out.y, out.z);
        }
        for (int i = 0; i < 3; i++)
            level.addParticle(ElsewhereParticleTypes.GLOAM_BIT, drops.x + random.nextGaussian() * 0.2,
                drops.y + random.nextGaussian() * 0.15, drops.z + random.nextGaussian() * 0.2, 0, -0.02, 0);
        // Gloam: a hiss going in, a drip coming out, loud enough to hear from a way off (16 blocks a volume)
        if (in) {
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.NEUTRAL, 0.6f,
                1.3f + random.nextFloat() * 0.2f, false);
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.HONEY_BLOCK_FALL, SoundSource.NEUTRAL, 1.0f,
                0.7f + random.nextFloat() * 0.1f, false);
        } else {
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.POINTED_DRIPSTONE_DRIP_LAVA, SoundSource.NEUTRAL, 1.2f,
                0.9f + random.nextFloat() * 0.2f, false);
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.NEUTRAL, 0.8f,
                1.15f + random.nextFloat() * 0.1f, false);
        }
    }

    /** A stain of Gloam on the face {@code hit}, with a few smaller ones sprayed round it on the same face. */
    private void stain(BlockHitResult hit) {
        Level level = level();
        RandomSource random = getRandom();
        Vec3 at = hit.getLocation();
        Vec3 normal = hit.getDirection().getUnitVec3();
        level.addParticle(ElsewhereParticleTypes.GLOAM_STAIN, at.x, at.y, at.z, normal.x * 1.3, normal.y * 1.3,
            normal.z * 1.3);
        // two ways along the face
        Vec3 along = hit.getDirection().getAxis() == Direction.Axis.Y ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 across = normal.cross(along);
        for (int i = 0; i < 6; i++) {
            Vec3 spot = at.add(along.scale(random.nextGaussian() * 0.55)).add(across.scale(random.nextGaussian() * 0.55));
            BlockPos behind = BlockPos.containing(spot.subtract(normal.scale(0.05)));
            BlockPos before = BlockPos.containing(spot.add(normal.scale(0.05)));
            // only where there is still a face: a block behind, open air in front
            if (level.getBlockState(behind).getCollisionShape(level, behind).isEmpty()
                || !level.getBlockState(before).getCollisionShape(level, before).isEmpty())
                continue;
            double size = 0.25 + random.nextFloat() * 0.3;
            level.addParticle(ElsewhereParticleTypes.GLOAM_STAIN, spot.x, spot.y, spot.z, normal.x * size,
                normal.y * size, normal.z * size);
        }
    }

    /** How far it moved last tick, in blocks (on the client). */
    public float flightSpeed() {
        return flightSpeed;
    }

    /** Whether it is seeping through a block as Gloam (on the client). */
    public boolean insideBlock() {
        return inBlock;
    }

    /** How much of it is Gloam, 0 to 1. */
    public float gloam(float partial) {
        return Mth.lerp(partial, gloamO, gloam);
    }

    /** How far it has changed coat, 0 to 1, from the one it wore where it set off to the one where it is going. */
    public float coatShift(float partial) {
        return Mth.lerp(partial, coatShiftO, coatShift);
    }

    /** The coat it wore where it set off ({@code from}), or wears where it is going. */
    public DroneCoat coat(boolean from) {
        FlightPath path = path();
        if (path == null)
            return DroneCoat.of(level().dimension());
        return from ? path.fromCoat() : path.toCoat();
    }

    /** How much the drone leans into a curve, in degrees, {@code partial} of the way from the last tick to this one. */
    public float roll(float partial) {
        return Mth.lerp(partial, rollO, roll);
    }

    /** How much the drone tips its nose up, in degrees. */
    public float pitch(float partial) {
        return Mth.lerp(partial, pitchO, pitch);
    }

    /** Drawn whole without flying: a drone shown in a screen, never in the world. */
    public void showcase() {
        drawScale = drawScaleO = 1;
    }

    /** How big it is drawn: nothing while its port lifts it out, and it shrinks away in the sky. */
    public float drawScale(float partial) {
        return Mth.lerp(partial, drawScaleO, drawScale);
    }

    /** How far the stack swings out to world x, in radians. */
    public float swingX(float partial) {
        return Mth.lerp(partial, swingXO, swingX);
    }

    /** How far the stack swings out to world z, in radians. */
    public float swingZ(float partial) {
        return Mth.lerp(partial, swingZO, swingZ);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    /** Which way its spot is from the player it flies to (degrees), on the client; NaN when it flies to no player. */
    public float facing() {
        return facing;
    }

    /** The player it waits for takes the stack with an empty hand; sneaking, from all the drones waiting for them. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        FlightPath path = path();
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || cargo().isEmpty()
            || path == null || !path.has(FlightPath.WAITING) || path.follow() != player.getId())
            return InteractionResult.PASS;
        if (player instanceof ServerPlayer server)
            DroneFlights.get(server.level().getServer()).collect(server, this);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
