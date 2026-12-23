package io.github.soryyyn.elsewhere.depths.dome;

import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Keeps the void out of a bubble round it. It stands on the side that was clicked, and a shaft drives it from there. */
public class VoidDomeBlock extends DirectionalKineticBlock implements IBE<VoidDomeBlockEntity> {
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateAll(Block.box(1, 1, 1, 15, 15, 16));

    public VoidDomeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredFacing(context);
        return defaultBlockState().setValue(FACING, shaft != null ? shaft.getOpposite() : context.getClickedFace());
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public Class<VoidDomeBlockEntity> getBlockEntityClass() {
        return VoidDomeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VoidDomeBlockEntity> getBlockEntityType() {
        return PressureMachines.VOID_DOME_ENTITY;
    }
}
