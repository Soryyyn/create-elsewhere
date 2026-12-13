package io.github.soryyyn.sticky.flight;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a Wax Drone fits. A drone is drawn from its feet: it takes up about 0.6 by 0.6 by 0.6 blocks above the
 * point it is at. Unloaded chunks count as open (no one sees a drone there) and are never loaded to check.
 */
public final class FlightSpace {
    /** Half the drone's width, and how far its body reaches above and below its feet, with a little room to spare. */
    private static final double HALF = 0.3, BELOW = 0.05, ABOVE = 0.6;
    /** The middle of a block: where a drone flying through that block is. */
    private static final VoxelShape MIDDLE = Shapes.box(0.2, 0.15, 0.2, 0.8, 0.8, 0.8);

    private FlightSpace() {
    }

    /** Whether a drone fits through the middle of the block at {@code pos}. */
    public static boolean open(Level level, BlockPos pos) {
        if (!level.isLoaded(pos))
            return true;
        if (level.isOutsideBuildHeight(pos))
            return pos.getY() >= level.getMaxY();
        BlockState state = level.getBlockState(pos);
        VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() || !Shapes.joinIsNotEmpty(shape, MIDDLE, BooleanOp.AND);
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

    /** Where a drone is when it flies through the middle of the block at {@code pos}: its feet. */
    public static Vec3 middle(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5);
    }
}
