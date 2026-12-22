package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.kinetics.base.IRotate;
import com.zurrtum.create.content.kinetics.base.KineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Carries rotation to every side, round any corner. It grows towards all that has a shaft there. */
public class VeinBlock extends KineticBlock implements IBE<VeinBlockEntity> {
    public static final BooleanProperty BEATING = BooleanProperty.create("beating");
    private static final VoxelShape[] SHAPES = shapes();

    public VeinBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(BEATING, false);
        for (BooleanProperty side : PipeBlock.PROPERTY_BY_DIRECTION.values())
            state = state.setValue(side, false);
        registerDefaultState(state);
    }

    private static VoxelShape[] shapes() {
        VoxelShape[] shapes = new VoxelShape[64];
        for (int i = 0; i < shapes.length; i++) {
            shapes[i] = Block.box(5, 5, 5, 11, 11, 11);
            for (Direction side : Direction.values())
                if ((i & 1 << side.ordinal()) != 0)
                    shapes[i] = Shapes.or(shapes[i], Block.box(side == Direction.WEST ? 0 : 6, side == Direction.DOWN ? 0 : 6,
                        side == Direction.NORTH ? 0 : 6, side == Direction.EAST ? 16 : 10, side == Direction.UP ? 16 : 10,
                        side == Direction.SOUTH ? 16 : 10));
        }
        return shapes;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BEATING).add(PipeBlock.PROPERTY_BY_DIRECTION.values().toArray(BooleanProperty[]::new));
        super.createBlockStateDefinition(builder);
    }

    private static boolean joins(LevelReader level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        BlockState state = level.getBlockState(next);
        return state.getBlock() instanceof IRotate turns && turns.hasShaftTowards(level, next, state, side.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values())
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), joins(context.getLevel(), context.getClickedPos(), side));
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), joins(level, pos, side));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int sides = 0;
        for (Direction side : Direction.values())
            if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)))
                sides |= 1 << side.ordinal();
        return SHAPES[sides];
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return true;
    }

    @Override
    public Class<VeinBlockEntity> getBlockEntityClass() {
        return VeinBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VeinBlockEntity> getBlockEntityType() {
        return LostMachines.VEIN_ENTITY;
    }
}
