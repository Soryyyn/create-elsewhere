package io.github.soryyyn.sticky.rebound;

import com.zurrtum.create.content.logistics.depot.EntityLauncher;
import net.minecraft.world.entity.Entity;

/**
 * Whether an entity is flying from a Weighted Ejector's (or a Slime Rebounder's) throw: only those bounce on when they
 * land on a rebounder. Every entity carries it (mixed into {@link Entity}); it is set where Create's
 * {@link EntityLauncher} throws an entity, on the side that moves it (the client for players, the server for the rest),
 * and lasts until the throw should have landed.
 */
public interface EjectorFlight {
    /** Ticks after the throw's flight time it still counts, for a landing lower than the target. */
    int LANDING_SLACK = 20;

    long createSticky$thrownUntil();

    void createSticky$setThrownUntil(long gameTime);

    static void thrown(Entity entity, EntityLauncher launcher) {
        ((EjectorFlight) entity).createSticky$setThrownUntil(entity.level().getGameTime()
            + (long) Math.ceil(launcher.getTotalFlyingTicks()) + LANDING_SLACK);
    }

    static boolean inFlight(Entity entity) {
        return entity.level().getGameTime() <= ((EjectorFlight) entity).createSticky$thrownUntil();
    }

    /** Ends the flight, so the entity bounces on only once per throw. */
    static void landed(Entity entity) {
        ((EjectorFlight) entity).createSticky$setThrownUntil(Long.MIN_VALUE);
    }
}
