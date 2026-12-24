package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.content.logistics.box.PackageEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Draught.Cell;
import io.github.soryyyn.elsewhere.mixin.ServerGamePacketListenerImplAccessor;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Carries what stands in a draught to the mouth, each as its weight allows. A player, and what they ride, is moved by their own client,
 * everything else by the server.
 */
final class Wind {
    private static final int MOST = 128;
    /** Blocks a tick at the mouth of a passage, for what is light and for creatures. */
    private static final double LIGHT = 0.95, HEAVY = 0.32;
    /** Below this it stands still, and costs nothing. */
    private static final double STILL = 0.03;
    /** Ticks something lies at the bars before it is gone: players see it that much later than the server moves it. */
    private static final int AT_BARS = 3;

    /** How far the wind has got hold of something, from 0 to 1, and for how many ticks it has been at the bars. */
    private static final class Grip {
        private float hold;
        private int atBars;
    }

    private final Map<Entity, Grip> caught = new HashMap<>();

    void stop() {
        caught.clear();
    }

    /**
     * Moves everything that stands in it for a tick, and says whether anything moved.
     *
     * @param spared  what it leaves alone
     * @param swallow what to do with items, experience and packages at the bars
     */
    boolean blow(Level level, Draught draught, float pulls, Predicate<Entity> spared, Consumer<Entity> swallow) {
        boolean moved = false;
        Set<Entity> still = new HashSet<>();
        for (Entity entity : level.getEntities((Entity) null, draught.bounds().inflate(1), spared.negate())) {
            Weight weight = Weight.of(entity);
            if (weight == null || pulls < weight.atm - 1 || still.size() >= MOST)
                continue;
            Cell cell = draught.carrying(entity.getBoundingBox());
            if (cell == null)
                continue;
            if (!entity.isLocalInstanceAuthoritative()) {
                moved |= !level.isClientSide() && weight.moves(pulls);
                mayFly(entity);
                continue;
            }
            still.add(entity);
            Grip grip = caught.computeIfAbsent(entity, any -> new Grip());
            moved |= carry(level, draught, cell, entity, weight, pulls, grip);
            boolean swallowed = weight == Weight.ITEMS || entity instanceof PackageEntity;
            grip.atBars = swallowed && draught.arrived(cell, entity.getBoundingBox()) ? grip.atBars + 1 : 0;
            if (grip.atBars > AT_BARS && !level.isClientSide())
                swallow.accept(entity);
        }
        caught.keySet().retainAll(still);
        return moved;
    }

    /** Else the server takes a player who is drawn up a shaft for one who cheats, and kicks them. */
    private static void mayFly(Entity entity) {
        entity.fallDistance = 0;
        if ((entity instanceof ServerPlayer player ? player : entity.getFirstPassenger()) instanceof ServerPlayer player) {
            ServerGamePacketListenerImplAccessor connection = (ServerGamePacketListenerImplAccessor) player.connection;
            connection.create_elsewhere$setAboveGroundTickCount(0);
            connection.create_elsewhere$setAboveGroundVehicleTickCount(0);
        }
    }

    private static boolean carry(Level level, Draught draught, Cell cell, Entity entity, Weight weight, float pulls, Grip grip) {
        boolean light = weight.atm <= Weight.SMALL.atm, ground = entity.onGround();
        Vec3 middle = entity.getBoundingBox().getCenter(), way = draught.way(cell, middle), motion = entity.getDeltaMovement();
        double togo = draught.togo(cell, middle), force = draught.pull(togo);
        grip.hold = Math.min(1, grip.hold + (light ? 0.06F : 0.02F));
        force *= weight == Weight.ITEMS ? 0.45 + 0.055 * pulls : Mth.clamp((pulls - weight.atm + 1) / 3, 0, 1);
        double speed = Math.min(LIGHT * force, light ? LIGHT : HEAVY);
        if (weight != Weight.ITEMS && grip.hold < 1)
            speed *= tug(level, entity, grip.hold);
        if (entity.isShiftKeyDown() && ground)
            speed *= 0.08;
        if (speed <= 0)
            return false;
        double ease = ground ? 0.3 : 0.12;
        entity.setDeltaMovement(Mth.lerp(ease, motion.x, way.x * speed), climb(level, entity, light, way, togo, force, speed), Mth.lerp(ease, motion.z, way.z * speed));
        entity.fallDistance = 0;
        if (!level.isClientSide()) {
            entity.needsSync = true;
            if (entity instanceof Mob mob && grip.hold > 0.12F)
                struggle(level, mob, way, togo);
        }
        return speed > STILL;
    }

    /** The part of its speed something has while the wind only gets hold of it, from 0 to 1: it comes and goes. */
    private static double tug(Level level, Entity entity, float hold) {
        return Mth.clamp(hold * 2.2 - 0.75 - 0.55 * Math.sin(level.getGameTime() * 0.42 + entity.getId() * 2.1), 0, 1);
    }

    /** How fast it goes up or down now. */
    private static double climb(Level level, Entity entity, boolean light, Vec3 way, double togo, double force, double speed) {
        double y = entity.getDeltaMovement().y;
        RandomSource random = level.getRandom();
        if (way.y > 0.45 || light && togo < 2.2)
            return Mth.lerp(0.25, y, way.y * speed) + entity.getGravity();
        if (way.y < -0.3)
            return Math.min(y, Mth.lerp(0.1, y, way.y * speed));
        if (entity.horizontalCollision && togo > 1.4 && speed > 0.05 && isAtStep(level, entity, way))
            return light ? 0.25 : 0.42;
        return entity.onGround() && light && random.nextFloat() < 0.12 * force ? 0.1 + random.nextFloat() * 0.14 : y;
    }

    /** Whether a step it could be drawn over is all that holds it, and not a wall. */
    private static boolean isAtStep(Level level, Entity entity, Vec3 way) {
        AABB box = entity.getBoundingBox().deflate(0.05, 0, 0.05).move(way.x * 0.45, 0.01, way.z * 0.45);
        return !level.noCollision(entity, box) && level.noCollision(entity, box.move(0, 1.05, 0));
    }

    /** A creature turns away and tries to run from it. */
    private static void struggle(Level level, Mob mob, Vec3 way, double togo) {
        mob.getNavigation().stop();
        if (togo <= 1.3 || Math.abs(way.x) + Math.abs(way.z) <= 0.2)
            return;
        float away = (float) Math.toDegrees(Math.atan2(way.x, -way.z)), turned = Mth.rotLerp(0.18F, mob.getYRot(), away);
        mob.setYRot(turned);
        mob.setYBodyRot(turned);
        mob.setYHeadRot(turned + 14 * Mth.sin(level.getGameTime() * 0.5F + mob.getId()));
    }
}
