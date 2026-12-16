package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.catnip.math.VoxelShaper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The shapes of a Gloam Siphon's two blocks: the same boxes as the model {@code tools/siphon_model.py} writes. */
final class GloamSiphonShapes {
    private static final VoxelShaper EXIT = down(Shapes.or(Block.box(3, 0, 3, 13, 6, 13), Block.box(2, 12, 2, 14, 16, 14),
        ribs(3, 6, 8), ribs(2, 8, 11), ribs(1, 11, 16)));
    private static final VoxelShaper ENTRY = down(Shapes.or(Block.box(2, 0, 2, 14, 4, 14), ribs(1, 0, 8),
        Block.box(1, 8, 1, 15, 10, 15), Block.box(0, 10, 0, 16, 16, 16)));

    private GloamSiphonShapes() {
    }

    private static VoxelShaper down(VoxelShape shape) {
        return VoxelShaper.forDirectional(shape, Direction.DOWN);
    }

    private static VoxelShape ribs(double at, double bottom, double top) {
        double far = 14 - at;
        return Shapes.or(Block.box(at, bottom, at, at + 2, top, at + 2), Block.box(far, bottom, at, far + 2, top, at + 2),
            Block.box(at, bottom, far, at + 2, top, far + 2), Block.box(far, bottom, far, far + 2, top, far + 2));
    }

    static VoxelShape exit(Direction facing) {
        return EXIT.get(facing);
    }

    static VoxelShape entry(Direction facing) {
        return ENTRY.get(facing);
    }
}
