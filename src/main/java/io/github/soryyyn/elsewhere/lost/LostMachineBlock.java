package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.foundation.block.IBE;
import java.util.Map;
import java.util.function.Supplier;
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

/** A machine of the void that is one block: a shaft drives it from behind, and it works on what is in front of it or all round it. */
public class LostMachineBlock<T extends KineticBlockEntity> extends DirectionalKineticBlock implements IBE<T> {
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateAll(Block.box(1, 1, 1, 15, 15, 16));
    private final Class<T> type;
    private final Supplier<BlockEntityType<T>> blockEntity;
    /** Whether it is placed to look where the player looks. The others stand on the side that was clicked. */
    private final boolean aimed;

    public LostMachineBlock(Class<T> type, Supplier<BlockEntityType<T>> blockEntity, boolean aimed, Properties properties) {
        super(properties);
        this.type = type;
        this.blockEntity = blockEntity;
        this.aimed = aimed;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredFacing(context);
        if (shaft != null)
            return defaultBlockState().setValue(FACING, shaft.getOpposite());
        return defaultBlockState().setValue(FACING, aimed ? context.getNearestLookingDirection() : context.getClickedFace());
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
    public Class<T> getBlockEntityClass() {
        return type;
    }

    @Override
    public BlockEntityType<? extends T> getBlockEntityType() {
        return blockEntity.get();
    }
}
