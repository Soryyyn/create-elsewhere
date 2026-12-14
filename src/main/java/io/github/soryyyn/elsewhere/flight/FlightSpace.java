package io.github.soryyyn.elsewhere.flight;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where a Gloam Drone fits. A drone is drawn from its feet: it takes up about 0.6 by 0.6 by 0.6 blocks above the
 * point it is at. Unloaded chunks count as open (no one sees a drone there) and are never loaded to check.
 */
public final class FlightSpace {
    /** Half the drone's width, and how far its body reaches above and below its feet, with a little room to spare. */
    private static final double HALF = 0.3, BELOW = 0.05, ABOVE = 0.6;

    private FlightSpace() {
    }

    /** Whether a whole drone fits with its feet at {@code feet}. */
    public static boolean clear(Level level, Vec3 feet) {
        AABB body = new AABB(feet.x - HALF, feet.y - BELOW, feet.z - HALF, feet.x + HALF, feet.y + ABOVE,
            feet.z + HALF);
        return !level.hasChunkAt(BlockPos.containing(feet)) || level.noBlockCollision(null, body);
    }

    /** Whether the middle of a drone with its feet at {@code feet} is inside a block: it flies through it. */
    public static boolean inside(Level level, Vec3 feet) {
        Vec3 middle = feet.add(0, 0.3, 0);
        return level.hasChunkAt(BlockPos.containing(middle))
            && !level.noBlockCollision(null, AABB.ofSize(middle, 0.16, 0.16, 0.16));
    }
}
