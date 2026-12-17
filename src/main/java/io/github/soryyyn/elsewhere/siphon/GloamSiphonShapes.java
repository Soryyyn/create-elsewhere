package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.catnip.math.VoxelShaper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The shapes of a Gloam Siphon: the outlines of the models {@code tools/siphon_model.py} writes. */
final class GloamSiphonShapes {
    private static final VoxelShaper
        SENDER = VoxelShaper.forDirectional(Block.box(0.5, 0, 0.5, 15.5, 16, 15.5), Direction.UP),
        RECEIVER = VoxelShaper.forDirectional(Shapes.or(Block.box(0.5, 0, 0.5, 15.5, 12, 15.5),
            Block.box(3.5, 12, 3.5, 12.5, 12.8, 12.5), Block.box(5, 12.8, 5, 11, 14.5, 11),
            Block.box(4, 14.5, 4, 12, 16, 12)), Direction.UP);

    private GloamSiphonShapes() {
    }

    static VoxelShape of(Direction facing, boolean receives) {
        return (receives ? RECEIVER : SENDER).get(facing);
    }
}
