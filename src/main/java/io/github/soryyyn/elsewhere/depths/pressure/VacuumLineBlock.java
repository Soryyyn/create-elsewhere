package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.kinetics.deployer.DeployerPlayer;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Carries negative pressure between pressure holders and pumps, and nothing else, engines neither: it never joins Create's fluid
 * pipes or anything that holds fluid or items. Like Create's pipe it is always open at two ends at least, so a lone one
 * runs straight. While pumps move pressure through it, it frosts over ({@link Frost}). A {@link Collar} on it holds it in the void
 * ({@link Stretch}) and lets pressure go further ({@link LineRun}).
 */
public class VacuumLineBlock extends PipeBlock implements EntityBlock, IWrenchable {
    public static final EnumProperty<Collar> COLLAR = EnumProperty.create("collar", Collar.class);
    private static final Map<Direction.Axis, VoxelShape> RINGS = Map.of(Direction.Axis.X, Block.box(6, 2, 2, 10, 14, 14),
        Direction.Axis.Y, Block.box(2, 6, 2, 14, 10, 14), Direction.Axis.Z, Block.box(2, 2, 6, 14, 14, 10));

    private final Function<BlockState, VoxelShape> shapes;

    public VacuumLineBlock(Properties properties) {
        super(6, properties);
        BlockState closed = defaultBlockState().setValue(Frost.LEVEL, 0).setValue(COLLAR, Collar.NONE);
        for (Direction side : Direction.values())
            closed = closed.setValue(PROPERTY_BY_DIRECTION.get(side), false);
        registerDefaultState(closed);
        shapes = getShapeForEachState(state -> {
            VoxelShape line = super.getShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty());
            return collar(state) == Collar.NONE ? line : Shapes.or(line, RINGS.get(ringed(state)));
        });
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, Frost.LEVEL, COLLAR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    /** The axis that a collar on it goes round: up and down where it can, as its blockstate draws it. */
    private static Direction.Axis ringed(BlockState state) {
        return state.getValue(UP) || state.getValue(DOWN) ? Direction.Axis.Y
            : state.getValue(NORTH) || state.getValue(SOUTH) ? Direction.Axis.Z : Direction.Axis.X;
    }

    /** A collar goes on where it can hold. A Deployer that lays a rig passes every piece, so it only puts one on where it is needed. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof CollarItem item))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (collar(state) != Collar.NONE || !item.collar.holds(level, pos.getY())
            || player instanceof DeployerPlayer && Collar.nearest(level, pos, ElsewhereConfig.COLLARS_APART - 1) != null)
            return InteractionResult.FAIL;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        level.setBlockAndUpdate(pos, state.setValue(COLLAR, item.collar));
        stack.consume(1, player);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1.2F, 0.8F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (collar(state) == Collar.NONE)
            return InteractionResult.PASS;
        Level level = context.getLevel();
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        takeOff(level, context.getClickedPos(), state);
        if (context.getPlayer() == null)
            Block.popResource(level, context.getClickedPos(), collar(state).item());
        else if (!context.getPlayer().isCreative())
            context.getPlayer().getInventory().placeItemBackInInventory(collar(state).item(), Prediction.SERVER_ONLY);
        IWrenchable.playRemoveSound(level, context.getClickedPos());
        return InteractionResult.SUCCESS;
    }

    static void takeOff(Level level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state.setValue(COLLAR, Collar.NONE));
    }

    /** The collar on what may be a vacuum line. */
    static Collar collar(BlockState state) {
        return state.getBlock() instanceof VacuumLineBlock ? state.getValue(COLLAR) : Collar.NONE;
    }

    /** Whether the line at that place goes on into another piece on that side. */
    static boolean joins(Level level, BlockPos pos, Direction side) {
        BlockPos there = pos.relative(side);
        return level.isLoaded(there) && isOpenAt(level.getBlockState(pos), side) && isOpenAt(level.getBlockState(there), side.getOpposite());
    }

    /** Only the void strains it. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level instanceof ServerLevel server && level.dimension() == Level.END ? (in, pos, there, line) -> ((VacuumLineBlockEntity) line).hang(server) : null;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return update(defaultBlockState(), context.getNearestLookingDirection(), null, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return update(state, direction, direction.getOpposite(), level, pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VacuumLineBlockEntity(pos, state);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int frost = state.getValue(Frost.LEVEL);
        int next = Frost.next(frost, level.getBlockEntity(pos) instanceof VacuumLineBlockEntity line ? line.perMinute() : 0);
        if (next != frost)
            level.setBlock(pos, state.setValue(Frost.LEVEL, next), Block.UPDATE_CLIENTS);
        if (next > 0)
            level.scheduleTick(pos, this, Frost.STEP);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Frost.drift(state, level, pos, random);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    public static boolean isOpenAt(BlockState state, Direction side) {
        return state.getBlock() instanceof VacuumLineBlock && state.getValue(PROPERTY_BY_DIRECTION.get(side));
    }

    /** Whether a vacuum line joins what is at that place on that side of it. */
    public static boolean canConnectTo(BlockGetter level, BlockPos neighbourPos, BlockState neighbour, Direction side) {
        if (neighbour.getBlock() instanceof VacuumLineBlock)
            return true;
        if (neighbour.getBlock() instanceof VacuumPumpBlock)
            return neighbour.getValue(VacuumPumpBlock.FACING).getAxis() == side.getAxis();
        return level.getBlockEntity(neighbourPos) instanceof PressureHolder;
    }

    private BlockState update(BlockState state, Direction preferred, @Nullable Direction ignore, BlockGetter level, BlockPos pos) {
        BlockState before = state;
        int openBefore = open(before);
        for (Direction side : Direction.values())
            if (side != ignore)
                state = state.setValue(PROPERTY_BY_DIRECTION.get(side), canConnectTo(level, pos.relative(side), level.getBlockState(pos.relative(side)), side));
        Direction only = null;
        for (Direction side : Direction.values())
            if (state.getValue(PROPERTY_BY_DIRECTION.get(side))) {
                if (only != null)
                    return state;
                only = side;
            }
        if (only != null)
            return state.setValue(PROPERTY_BY_DIRECTION.get(only.getOpposite()), true);
        if (openBefore == 2)
            return before;
        return state.setValue(PROPERTY_BY_DIRECTION.get(preferred), true).setValue(PROPERTY_BY_DIRECTION.get(preferred.getOpposite()), true);
    }

    private static int open(BlockState state) {
        int open = 0;
        for (Direction side : Direction.values())
            if (state.getValue(PROPERTY_BY_DIRECTION.get(side)))
                open++;
        return open;
    }
}
