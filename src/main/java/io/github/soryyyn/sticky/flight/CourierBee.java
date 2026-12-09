package io.github.soryyyn.sticky.flight;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import org.jspecify.annotations.Nullable;

/**
 * A bee taking off from or landing at a hive or player, with the stack it carries hanging below it. Only for show: it
 * has no AI, can't be hurt, isn't saved, and {@link BeeFlights} moves it along a {@link FlightPath} every tick. It
 * goes away by itself as soon as nothing moves it anymore.
 * <p>
 * The client flies it along the same path itself, between the server's updates: it turns towards where it flies,
 * banks into curves and tips its nose up as it climbs, the stack swings below it, and it leaves a trail (honey drops;
 * flames with Fire Resistant Wings, purple sparkles with Low Gravity Wings; a portal swirl where it leaves for or
 * comes from another dimension).
 */
public class CourierBee extends Bee {
    private static final EntityDataAccessor<ItemStack> CARGO =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<FlightPath> PATH =
        SynchedEntityData.defineId(CourierBee.class, FlightPath.SERIALIZER);
    private static final float MAX_SWING = 0.7f;
    /** How many ticks before a block the bee starts melting, and how long it takes to spring back into shape. */
    private static final int MELT_TICKS = 4, POP_TICKS = 6;

    private long drivenAt;

    // client only: how it's drawn, now and a tick ago
    private boolean placed;
    private float roll, rollO, pitch, pitchO, drawScale = 1, drawScaleO = 1;
    private float swingX, swingZ, swingXO, swingZO, swingSpeedX, swingSpeedZ;
    /** Whether it melts through a block: hidden, with a honey splash where it goes in and comes out. */
    private boolean inBlock;
    private Vec3 lastPos = Vec3.ZERO;
    /** How flat it is squished, -1 to 1: a drop of honey at 1, stretched tall below 0. */
    private float squish, squishO;
    private int sinceOut = POP_TICKS;

    public CourierBee(EntityType<? extends CourierBee> type, Level level) {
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

    /** Flies the bee along {@code path} (on the server): to where it is on it now, facing where it's going. */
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
        Vec3 pos = path.at(level, t);
        Vec3 before = path.at(level, Math.max(0, t - step));
        Vec3 after = path.at(level, Math.min(1, t + step));
        Vec3 speed = after.subtract(before).scale(0.5);
        Vec3 accel = after.add(before).subtract(pos.scale(2));

        float yaw = placed ? yBodyRot : getYRot();
        float oldYaw = yaw;
        Entity player = path.nearlyHovering(t) ? level.getEntity(path.follow()) : null;
        if (player != null) {
            // hovering in front of the player: it turns to face them
            Vec3 look = player.getEyePosition().subtract(pos);
            yaw = Mth.rotLerp(0.3f, yaw, (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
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

        // the stack hangs from the bee: it lags behind when the bee speeds up and swings out in curves
        swingXO = swingX;
        swingZO = swingZ;
        swingSpeedX = (swingSpeedX - (float) accel.x * 5 - swingX * 0.3f) * 0.82f;
        swingSpeedZ = (swingSpeedZ - (float) accel.z * 5 - swingZ * 0.3f) * 0.82f;
        swingX = Mth.clamp(swingX + swingSpeedX, -MAX_SWING, MAX_SWING);
        swingZ = Mth.clamp(swingZ + swingSpeedZ, -MAX_SWING, MAX_SWING);

        // through a block: it melts into a drop of honey just before, splats into it, seeps through and springs back
        // into shape on the other side
        boolean inside = FlightSpace.inside(level, pos);
        int meltIn = 0;
        if (!inside)
            for (int ahead = 1; ahead <= MELT_TICKS && t + ahead * step <= 1; ahead++)
                if (FlightSpace.inside(level, path.at(level, t + ahead * step))) {
                    meltIn = ahead;
                    break;
                }
        if (placed && inside != inBlock)
            splash(lastPos.lerp(pos, 0.5), inside);
        if (inBlock && !inside)
            sinceOut = 0;
        inBlock = inside;
        lastPos = pos;
        float melt = inside ? 1 : meltIn > 0 ? 1 - (meltIn - 1) / (float) MELT_TICKS : 0;
        float size = 1 - 0.65f * melt;
        float squishNow = melt;
        if (sinceOut < POP_TICKS) {
            float x = sinceOut / (float) POP_TICKS;
            size = Math.min(size, 0.35f + 0.65f * spring(x));
            squishNow = -0.5f * Mth.sin(x * Mth.PI) * (1 - x);
        }
        sinceOut++;
        squishO = squish;
        squish = squishNow;
        if (meltIn > 0 && getRandom().nextFloat() < 0.7f)
            level.addParticle(ParticleTypes.FALLING_HONEY, pos.x + getRandom().nextGaussian() * 0.15, pos.y + 0.1,
                pos.z + getRandom().nextGaussian() * 0.15, 0, 0, 0);

        drawScaleO = drawScale;
        drawScale = inside ? 0 : path.scale(t) * size;
        setPos(pos);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        if (!placed) {
            // first tick seen: no sliding in from wherever the entity was spawned
            setOldPosAndRot();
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

    private void trail(FlightPath path, float t, Vec3 pos, Vec3 speed) {
        if (drawScale < 0.2f)
            return;
        Level level = level();
        RandomSource random = getRandom();
        Vec3 behind = pos.add(0, 0.3, 0).subtract(speed.scale(0.6));
        if (!cargo().isEmpty() && random.nextFloat() < 0.08f)
            level.addParticle(ParticleTypes.FALLING_HONEY, pos.x + random.nextGaussian() * 0.1, pos.y - 0.05,
                pos.z + random.nextGaussian() * 0.1, 0, 0, 0);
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
        // a portal opens where it leaves this world, or comes into it
        if (path.portal(t))
            for (int i = 0; i < 6; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = 0.6 + random.nextDouble() * 0.5;
                level.addParticle(ParticleTypes.PORTAL, pos.x + Math.cos(angle) * radius, pos.y + 0.3
                    + random.nextGaussian() * 0.3, pos.z + Math.sin(angle) * radius, -Math.cos(angle) * 0.6,
                    0, -Math.sin(angle) * 0.6);
            }
    }

    /** Grows past full size a little and back: 0 at 0, 1 from 1 on. */
    private static float spring(float x) {
        if (x >= 1)
            return 1;
        float c = 1.7f;
        float u = x - 1;
        return Math.max(0, 1 + (c + 1) * u * u * u + c * u * u);
    }

    /** A big splash of honey: the bee squelches into a block ({@code in}) or out of it. */
    private void splash(Vec3 at, boolean in) {
        Level level = level();
        RandomSource random = getRandom();
        Vec3 middle = at.add(0, 0.3, 0);
        // big blobs of honey flung out all round, bits of honey block, and drips running down
        for (int i = 0; i < 34; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6 + 0.5, random.nextGaussian())
                .normalize().scale(0.12 + random.nextFloat() * 0.22);
            level.addParticle(StickyParticleTypes.HONEY_SPLAT, middle.x + out.x, middle.y + out.y, middle.z + out.z,
                out.x, out.y + 0.08, out.z);
        }
        BlockParticleOption honey = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HONEY_BLOCK.defaultBlockState());
        for (int i = 0; i < 40; i++)
            level.addParticle(honey, middle.x + random.nextGaussian() * 0.3, middle.y + random.nextGaussian() * 0.3,
                middle.z + random.nextGaussian() * 0.3, random.nextGaussian() * 0.3, 0.15 + random.nextFloat() * 0.3,
                random.nextGaussian() * 0.3);
        for (int i = 0; i < 16; i++)
            level.addParticle(ParticleTypes.FALLING_HONEY, middle.x + random.nextGaussian() * 0.5,
                middle.y + random.nextGaussian() * 0.4, middle.z + random.nextGaussian() * 0.5, 0, 0, 0);
        level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.NEUTRAL, 1.2f,
            (in ? 0.7f : 1.05f) + random.nextFloat() * 0.2f, false);
        level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.NEUTRAL, 1,
            in ? 0.85f : 1.2f, false);
        if (in)
            level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.HONEY_DRINK.value(), SoundSource.NEUTRAL,
                0.6f, 0.6f, false);
    }

    /** How flat it is squished, -1 to 1: a drop of honey at 1 (melting), stretched tall below 0 (springing back). */
    public float squish(float partial) {
        return Mth.lerp(partial, squishO, squish);
    }

    /** How much the bee leans into a curve, in degrees, {@code partial} of the way from the last tick to this one. */
    public float roll(float partial) {
        return Mth.lerp(partial, rollO, roll);
    }

    /** How much the bee tips its nose up, in degrees. */
    public float pitch(float partial) {
        return Mth.lerp(partial, pitchO, pitch);
    }

    /** How big it is drawn: it pops out of hives, goes into them and shrinks away in the sky. */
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

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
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
