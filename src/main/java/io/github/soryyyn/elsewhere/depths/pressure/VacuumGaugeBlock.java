package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.contraption.transformable.TransformableBlock;
import com.zurrtum.create.content.contraptions.StructureTransform;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.zurrtum.create.content.kinetics.gauge.GaugeBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shows how strong the vacuum in a line is. The line runs straight through it, so it is a piece of the run ({@link LineRun}). It is
 * built, put down and turned as Create's gauges are, with their two properties: the side its dial looks to, away from its plate, and which
 * of the two ways across that the line takes. It frosts over with the line ({@link Frost}).
 */
public class VacuumGaugeBlock extends Block implements IBE<VacuumGaugeBlockEntity>, IWrenchable, TransformableBlock {
    public static final EnumProperty<Direction> FACING = DirectionalAxisKineticBlock.FACING;
    public static final BooleanProperty ALONG_FIRST = DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE;

    public VacuumGaugeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(ALONG_FIRST, false).setValue(Frost.LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, ALONG_FIRST, Frost.LEVEL));
    }

    /** The way the line runs through it. */
    public static Axis line(BlockState state) {
        return across(state.getValue(FACING).getAxis(), state.getValue(ALONG_FIRST));
    }

    private static Axis across(Axis facing, boolean first) {
        if (facing == Axis.X)
            return first ? Axis.Y : Axis.Z;
        return first ? Axis.X : facing == Axis.Y ? Axis.Z : Axis.Y;
    }

    /** Whether there is a dial on that side: on both sides of a line that lies on its plate, else only away from the plate. */
    public static boolean hasDial(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        return side.getAxis().isHorizontal() && (facing.getAxis().isVertical() ? side.getAxis() != line(state) : side == facing);
    }

    /** Put on a line, it goes on with it and looks to the player. Else it stands on what it was put on, along the line beside it, if there is one. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        if (joins(context, facing.getOpposite()))
            for (Direction looked : context.getNearestLookingDirections())
                if (looked.getAxis().isHorizontal() && looked.getAxis() != facing.getAxis())
                    return facing(looked.getOpposite(), facing.getAxis());
        boolean first = facing.getAxis().isVertical() ? context.getHorizontalDirection().getAxis() == Axis.Z : facing.getAxis() == Axis.Z;
        Axis usual = across(facing.getAxis(), first), other = across(facing.getAxis(), !first);
        return facing(facing, joined(context, other) > joined(context, usual) ? other : usual);
    }

    private BlockState facing(Direction facing, Axis line) {
        return defaultBlockState().setValue(FACING, facing).setValue(ALONG_FIRST, across(facing.getAxis(), true) == line);
    }

    private static int joined(BlockPlaceContext context, Axis line) {
        return (joins(context, line.getPositive()) ? 1 : 0) + (joins(context, line.getNegative()) ? 1 : 0);
    }

    private static boolean joins(BlockPlaceContext context, Direction side) {
        BlockPos there = context.getClickedPos().relative(side);
        return VacuumLineBlock.canConnectTo(context.getLevel(), there, context.getLevel().getBlockState(there), side);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GaugeBlock.GAUGE.get(state.getValue(FACING), state.getValue(ALONG_FIRST));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Frost.grow(state, level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Frost.drift(state, level, pos, random);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return getBlockEntityOptional(level, pos).map(VacuumGaugeBlockEntity::strength).orElse(0);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return (rotation.ordinal() % 2 == 1 ? state.cycle(ALONG_FIRST) : state).setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    /** As it is turned on a contraption, Create's gauges alike. */
    @Override
    public BlockState transform(BlockState state, StructureTransform transform) {
        if (transform.mirror != null)
            state = mirror(state, transform.mirror);
        if (transform.rotationAxis == Axis.Y)
            return rotate(state, transform.rotation);
        Direction facing = transform.rotateFacing(state.getValue(FACING));
        return (transform.rotationAxis == facing.getAxis() && transform.rotation.ordinal() % 2 == 1 ? state.cycle(ALONG_FIRST) : state).setValue(FACING, facing);
    }

    @Override
    public Class<VacuumGaugeBlockEntity> getBlockEntityClass() {
        return VacuumGaugeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VacuumGaugeBlockEntity> getBlockEntityType() {
        return PressureBlocks.VACUUM_GAUGE_ENTITY;
    }
}
