package io.github.soryyyn.elsewhere.gullet;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The shapes of a Gloam Gullet's blocks: its rim and the pool, level inside it, above and below. The same as the models
 * {@code tools/gullet_model.py} writes.
 */
final class GloamGulletShapes {
    static final double RIM_HEIGHT = 13, POOL_HEIGHT = 12, POOL_BOTTOM = 1;
    private static final double RIM_WIDTH = 6;
    /** From the middle of the Gullet to its rim. */
    static final double POOL_RADIUS = 24 - RIM_WIDTH;

    private static final Map<GulletPart, VoxelShape> SHAPES = new EnumMap<>(GulletPart.class);

    static {
        for (GulletPart part : GulletPart.values())
            SHAPES.put(part, shape(part));
    }

    private GloamGulletShapes() {
    }

    static VoxelShape of(GulletPart part) {
        return SHAPES.get(part);
    }

    private static VoxelShape shape(GulletPart part) {
        VoxelShape shape = Block.box(0, POOL_BOTTOM, 0, 16, POOL_HEIGHT, 16);
        if (part.x != 0)
            shape = Shapes.or(shape, rim(part.x < 0 ? 0 : 16 - RIM_WIDTH, 0, RIM_WIDTH, 16));
        if (part.z != 0)
            shape = Shapes.or(shape, rim(0, part.z < 0 ? 0 : 16 - RIM_WIDTH, 16, RIM_WIDTH));
        return shape;
    }

    private static VoxelShape rim(double x, double z, double width, double depth) {
        return Block.box(x, 0, z, x + width, RIM_HEIGHT, z + depth);
    }
}
