package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.block.WrenchableDirectionalBlock;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A mouth that draws in what is loose, behind two flaps. It faces what it draws from, what it swallows goes out at its back. Side by
 * side, Intakes that face the same way are one wide mouth. Redstone shuts it.
 */
public class IntakeBlock extends WrenchableDirectionalBlock implements IBE<IntakeBlockEntity> {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** A dusting on its front for each weight it moves, much thinner than on a line. */
    public static final IntegerProperty FROST = IntegerProperty.create("frost", 0, Weight.values().length);
    /** Whether another Intake joins it there, so there is no wall between them: by the side of a mouth that faces up, the way it is drawn. */
    public static final Map<Direction, BooleanProperty> JOINS = Map.of(Direction.SOUTH, BooleanProperty.create("upper"), Direction.NORTH,
        BooleanProperty.create("lower"), Direction.EAST, BooleanProperty.create("left"), Direction.WEST, BooleanProperty.create("right"));
    /** Pixels its walls are thick, and how far its bars are from its back. */
    private static final double WALL = 2, BARS = 5;
    private final Function<BlockState, VoxelShape> open;

    public IntakeBlock(Properties properties) {
        super(properties);
        BlockState alone = defaultBlockState().setValue(FACING, Direction.UP).setValue(POWERED, false).setValue(FROST, 0);
        for (BooleanProperty joins : JOINS.values())
            alone = alone.setValue(joins, false);
        registerDefaultState(alone);
        open = getShapeForEachState(IntakeBlock::open, POWERED, FROST);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(POWERED, FROST));
        JOINS.values().forEach(builder::add);
    }

    /** The side of the world that a side of a mouth is on which is drawn facing up. */
    public static Direction turned(Direction drawn, Direction facing) {
        if (facing == Direction.UP || drawn.getAxis() == Direction.Axis.X && facing == Direction.DOWN)
            return drawn;
        if (facing == Direction.DOWN)
            return drawn.getOpposite();
        return switch (drawn) {
            case SOUTH -> Direction.UP;
            case NORTH -> Direction.DOWN;
            case EAST -> facing.getClockWise();
            default -> facing.getCounterClockWise();
        };
    }

    /** Whether there is another part of its mouth on that side of the world. */
    public static boolean isJoined(BlockState state, Direction side) {
        BooleanProperty joins = joins(state, side);
        return joins != null && state.getValue(joins);
    }

    private static @Nullable BooleanProperty joins(BlockState state, Direction side) {
        for (Map.Entry<Direction, BooleanProperty> each : JOINS.entrySet())
            if (turned(each.getKey(), state.getValue(FACING)) == side)
                return each.getValue();
        return null;
    }

    private static BlockState join(BlockState state, Direction side, BlockState beside) {
        BooleanProperty joins = joins(state, side);
        return joins == null ? state : state.setValue(joins, beside.getBlock() instanceof IntakeBlock && beside.getValue(FACING) == state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos besidePos,
        BlockState beside, RandomSource random) {
        return join(state, side, beside);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return moved(state, rotation::rotate);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return moved(state, mirror::mirror);
    }

    private static BlockState moved(BlockState state, UnaryOperator<Direction> to) {
        BlockState moved = state.setValue(FACING, to.apply(state.getValue(FACING)));
        for (Direction side : Direction.values())
            if (joins(state, side) != null)
                moved = moved.setValue(joins(moved, to.apply(side)), isJoined(state, side));
        return moved;
    }

    /** Like the Intake it is put beside, else its back on what takes items, else its mouth to the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace(), facing = context.getNearestLookingDirection().getOpposite();
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            BlockPos on = pos.relative(side.getOpposite());
            BlockState there = level.getBlockState(on);
            if (there.getBlock() instanceof IntakeBlock && there.getValue(FACING).getAxis() != side.getAxis())
                facing = there.getValue(FACING);
            else if (level.getBlockEntity(on) != null && PressureHolder.at(level, on) == null)
                facing = side;
        }
        BlockState state = defaultBlockState().setValue(FACING, facing).setValue(POWERED, level.hasNeighborSignal(pos));
        for (Direction beside : Direction.values())
            state = join(state, beside, level.getBlockState(pos.relative(beside)));
        return state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        super.neighborChanged(state, level, pos, block, orientation, moved);
        boolean powered = level.hasNeighborSignal(pos);
        if (!level.isClientSide() && powered != state.getValue(POWERED))
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Frost.drift(state, level, pos, state.getValue(FACING), state.getValue(FROST) / 2, random);
    }

    /** Once it draws and its flaps are open, things go in as far as the bars. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(POWERED) || state.getValue(FROST) == 0 ? Shapes.block() : open.apply(state);
    }

    private static VoxelShape open(BlockState state) {
        Direction facing = state.getValue(FACING);
        VoxelShape shape = slab(facing.getOpposite(), BARS);
        for (Direction side : Direction.values())
            if (side.getAxis() != facing.getAxis() && !isJoined(state, side))
                shape = Shapes.or(shape, slab(side, WALL));
        return shape;
    }

    /** So many pixels of a block, on that side of it. */
    private static VoxelShape slab(Direction side, double thick) {
        double x = side.getStepX(), y = side.getStepY(), z = side.getStepZ(), rest = 16 - thick;
        return Block.box(x > 0 ? rest : 0, y > 0 ? rest : 0, z > 0 ? rest : 0, x < 0 ? thick : 16, y < 0 ? thick : 16, z < 0 ? thick : 16);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<IntakeBlockEntity> getBlockEntityClass() {
        return IntakeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends IntakeBlockEntity> getBlockEntityType() {
        return PressureMachines.INTAKE_ENTITY;
    }
}
