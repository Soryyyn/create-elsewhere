package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The heart of a small world that drifts in the void: a place that came loose, in a bubble of its own. */
public class ElsewhereBlock extends Block implements IBE<ElsewhereBlockEntity> {
    private static final VoxelShape SHAPE = box(4, 4, 4, 12, 12, 12);

    public ElsewhereBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Class<ElsewhereBlockEntity> getBlockEntityClass() {
        return ElsewhereBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ElsewhereBlockEntity> getBlockEntityType() {
        return LostMachines.ELSEWHERE_ENTITY;
    }
}
