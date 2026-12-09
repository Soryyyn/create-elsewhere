package io.github.soryyyn.sticky.flight;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import org.joml.Vector3f;
import org.joml.Vector3fc;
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
    // the path, in pieces: anchor, heading, start, reach, follow, and duration/side/flags/landing packed in one int
    private static final EntityDataAccessor<Vector3fc> PATH_ANCHOR =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> PATH_HEADING =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> PATH_START =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> PATH_REACH =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PATH_FOLLOW =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PATH_SHAPE =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.INT);
    private static final float MAX_SWING = 0.7f;

    private long drivenAt;
    private @Nullable FlightPath path;

    // client only: how it's drawn, now and a tick ago
    private boolean placed;
    private float roll, rollO, pitch, pitchO, drawScale = 1, drawScaleO = 1;
    private float swingX, swingZ, swingXO, swingZO, swingSpeedX, swingSpeedZ;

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
        builder.define(PATH_ANCHOR, new Vector3f());
        builder.define(PATH_HEADING, new Vector3f(0, 0, 1));
        builder.define(PATH_START, 0L);
        builder.define(PATH_REACH, 0f);
        builder.define(PATH_FOLLOW, -1);
        builder.define(PATH_SHAPE, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == PATH_ANCHOR || key == PATH_HEADING || key == PATH_START || key == PATH_REACH
            || key == PATH_FOLLOW || key == PATH_SHAPE)
            path = null;
    }

    /** The path it flies, or null before it has one. */
    public @Nullable FlightPath path() {
        if (path == null && entityData.get(PATH_SHAPE) != 0) {
            int shape = entityData.get(PATH_SHAPE);
            Vector3fc anchor = entityData.get(PATH_ANCHOR), heading = entityData.get(PATH_HEADING);
            // the heading is flat: its y is the path's height
            path = new FlightPath((shape & 1) != 0, new Vec3(anchor.x(), anchor.y(), anchor.z()),
                new Vec3(heading.x(), 0, heading.z()), entityData.get(PATH_REACH), heading.y(),
                entityData.get(PATH_START), shape >>> 12, (shape & 2) != 0 ? 1 : -1, (shape >>> 4) & 0xFF,
                entityData.get(PATH_FOLLOW));
        }
        return path;
    }

    private void setPath(FlightPath path) {
        entityData.set(PATH_ANCHOR, new Vector3f((float) path.anchor().x, (float) path.anchor().y,
            (float) path.anchor().z));
        entityData.set(PATH_HEADING, new Vector3f((float) path.heading().x, (float) path.height(),
            (float) path.heading().z));
        entityData.set(PATH_START, path.start());
        entityData.set(PATH_REACH, (float) path.reach());
        entityData.set(PATH_FOLLOW, path.follow());
        entityData.set(PATH_SHAPE, (path.landing() ? 1 : 0) | (path.side() > 0 ? 2 : 0) | 4
            | (path.flags() & 0xFF) << 4 | Math.min(path.duration(), 0xFFFFF) << 12);
        this.path = path;
    }

    public ItemStack cargo() {
        return entityData.get(CARGO);
    }

    public void setCargo(ItemStack cargo) {
        entityData.set(CARGO, cargo.copy());
    }

    /** Flies the bee along {@code path} (on the server): to where it is on it now, facing where it's going. */
    public void fly(FlightPath path, long gameTime) {
        if (!path.equals(this.path))
            setPath(path);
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
        Entity player = path.landing() && path.follow() >= 0 && t > 0.7f ? level.getEntity(path.follow()) : null;
        if (player != null) {
            // hovering in front of the player: it turns to face them
            Vec3 look = player.getEyePosition().subtract(pos);
            yaw = Mth.rotLerp(0.3f, yaw, (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
        } else if (speed.horizontalDistanceSqr() > 0.03 * 0.03)
            yaw = Mth.rotLerp(0.4f, yaw, (float) (Mth.atan2(speed.z, speed.x) * Mth.RAD_TO_DEG) - 90);
        else if (!placed)
            yaw = (float) (Mth.atan2(path.heading().z, path.heading().x) * Mth.RAD_TO_DEG) - 90;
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

        drawScaleO = drawScale;
        drawScale = path.scale(t);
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
        boolean portal = path.has(FlightPath.OTHER_WORLD) && (path.landing() ? t < 0.22f : t > 0.78f);
        if (portal)
            for (int i = 0; i < 6; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = 0.6 + random.nextDouble() * 0.5;
                level.addParticle(ParticleTypes.PORTAL, pos.x + Math.cos(angle) * radius, pos.y + 0.3
                    + random.nextGaussian() * 0.3, pos.z + Math.sin(angle) * radius, -Math.cos(angle) * 0.6,
                    0, -Math.sin(angle) * 0.6);
            }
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
