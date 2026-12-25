package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.block.WrenchableDirectionalBlock;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;

/**
 * Sits in a vacuum line and lets only so many VU on, as set on it with Create's value box: from its back to its front. Its wheel is on top,
 * or, where the line runs up and down, on the side the player stood on. While pressure goes through, it frosts over ({@link Frost}).
 */
public class VacuumRegulatorBlock extends WrenchableDirectionalBlock implements IBE<VacuumRegulatorBlockEntity> {
    /** The side its wheel is on where the line through it runs up and down. */
    public static final EnumProperty<Direction> WHEEL = EnumProperty.create("wheel", Direction.class, Direction.Plane.HORIZONTAL);

    public VacuumRegulatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WHEEL, Direction.NORTH).setValue(Frost.LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(WHEEL, Frost.LEVEL));
    }

    /** The side its wheel is on. */
    public static Direction wheel(BlockState state) {
        return state.getValue(FACING).getAxis().isVertical() ? state.getValue(WHEEL) : Direction.UP;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Frost.drift(state, level, pos, random);
    }

    /** As the pump: along the line beside it nearest to where the player looks, its front towards the player, away when sneaking. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction front = null;
        for (Direction looked : context.getNearestLookingDirections()) {
            BlockPos next = context.getClickedPos().relative(looked);
            if (front == null && VacuumLineBlock.canConnectTo(context.getLevel(), next, context.getLevel().getBlockState(next), looked))
                front = looked;
        }
        if (front == null)
            front = context.getNearestLookingDirection();
        for (Direction looked : context.getNearestLookingDirections())
            if (looked.getAxis() == front.getAxis()) {
                front = looked.getOpposite();
                break;
            }
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        return defaultBlockState().setValue(FACING, sneaking ? front.getOpposite() : front)
            .setValue(WHEEL, context.getHorizontalDirection().getOpposite());
    }

    /** Turned round, or its wheel to the next side when that is where the wrench is put on a line that runs up and down. */
    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return state.getValue(FACING).getAxis() == face.getAxis() && face.getAxis() == Axis.Y ? state.setValue(WHEEL, state.getValue(WHEEL).getClockWise())
            : state.setValue(FACING, state.getValue(FACING).getOpposite());
    }

    @Override
    public BlockState updateAfterWrenched(BlockState turned, UseOnContext context) {
        if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof VacuumRegulatorBlockEntity regulator)
            regulator.settle();
        return super.updateAfterWrenched(turned, context);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return super.rotate(state, rotation).setValue(WHEEL, rotation.rotate(state.getValue(WHEEL)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(WHEEL, mirror.mirror(state.getValue(WHEEL)));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof VacuumRegulatorBlockEntity regulator)
            regulator.lookAgain();
        return state;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<VacuumRegulatorBlockEntity> getBlockEntityClass() {
        return VacuumRegulatorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VacuumRegulatorBlockEntity> getBlockEntityType() {
        return PressureBlocks.VACUUM_REGULATOR_ENTITY;
    }
}
