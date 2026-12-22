package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A bubble without an edge. Only a knock from the front gets a mob out: seen from inside, it leaves backwards. */
public final class Turnback {
    private static final double KNOCKED_OUT = 0.15, STEP_IN = 1;
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3};

    private Turnback() {
    }

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(Turnback::tick);
    }

    private static void tick(ServerLevel level) {
        for (Domes.Dome dome : Domes.in(level))
            if (dome.law() == Law.TURNBACK)
                for (Entity entity : level.getEntities((Entity) null, AABB.ofSize(dome.middle(), 0, 0, 0).inflate(dome.radius() + 5), Turnback::bound))
                    turn(level, dome, entity);
    }

    private static boolean bound(Entity entity) {
        return entity.isAlive() && !entity.isPassenger() && !(entity instanceof Player || entity instanceof AbstractContraptionEntity || entity instanceof AbstractMinecart
            || entity instanceof SuperGlueEntity);
    }

    private static void turn(ServerLevel level, Domes.Dome dome, Entity entity) {
        Vec3 middle = entity.getBoundingBox().getCenter(), moved = entity.position().subtract(entity.oldPosition());
        Vec3 now = middle.subtract(dome.middle()), before = middle.subtract(moved).subtract(dome.before());
        if (in(dome, now) || !in(dome, before) || leavesBackwards(entity))
            return;
        Vec3 step = now.subtract(before);
        Direction.Axis axis = Direction.getApproximateNearest(step).getAxis();
        double out = now.get(axis), side = Math.signum(out);
        for (double far = Math.abs(out) - STEP_IN; far > 0; far -= 0.5) {
            Vec3 there = now.with(axis, -side * far);
            if (!in(dome, there))
                continue;
            for (int height : HEIGHTS) {
                Vec3 by = there.subtract(now).add(0, height, 0);
                if (axis != Direction.Axis.Y && !level.noCollision(entity, entity.getBoundingBox().move(by)))
                    continue;
                entity.setPos(entity.position().add(by));
                return;
            }
        }
    }

    private static boolean in(Domes.Dome dome, Vec3 from) {
        return Math.abs(Math.round(from.y)) <= Domes.reach(dome.radius(), (int) Math.round(from.x), (int) Math.round(from.z));
    }

    private static boolean leavesBackwards(Entity entity) {
        return entity instanceof LivingEntity && entity.getDeltaMovement().multiply(1, 0, 1).dot(Vec3.directionFromRotation(0, entity.getYRot())) < -KNOCKED_OUT;
    }
}
