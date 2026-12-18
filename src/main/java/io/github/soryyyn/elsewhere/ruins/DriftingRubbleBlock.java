package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Pieces of a wall that hang in the air, turning slowly (DriftingRubbleRenderer). The biggest can be stood on. */
public class DriftingRubbleBlock extends DrawnBlock {
    private static final VoxelShape SHAPE = column(10, 3, 12);

    public DriftingRubbleBlock(Properties properties) {
        super(properties, () -> RuinsBlocks.RUBBLE_ENTITY);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
