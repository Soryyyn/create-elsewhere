package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import io.github.soryyyn.elsewhere.depths.CableItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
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
import org.jspecify.annotations.Nullable;

/**
 * Carries negative pressure between pressure holders and pumps, and nothing else, engines neither: it never joins Create's fluid
 * pipes or anything that holds fluid or items. Like Create's pipe it is always open at two ends at least, so a lone one
 * runs straight. While pumps move pressure through it, it frosts over ({@link Frost}). A cable along it holds it in the void and
 * lets pressure go further ({@link LineCable}).
 */
public class VacuumLineBlock extends PipeBlock implements EntityBlock, IWrenchable {
    public static final EnumProperty<LineCable> CABLE = EnumProperty.create("cable", LineCable.class);
    /** The most pieces that count as one line. */
    static final int MOST = 4096;

    public VacuumLineBlock(Properties properties) {
        super(6, properties);
        BlockState closed = defaultBlockState().setValue(Frost.LEVEL, 0).setValue(CABLE, LineCable.NONE);
        for (Direction side : Direction.values())
            closed = closed.setValue(PROPERTY_BY_DIRECTION.get(side), false);
        registerDefaultState(closed);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, Frost.LEVEL, CABLE);
    }

    /** A cable is tied to the next piece from there on that has none, if it reaches that. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        LineCable cable = LineCable.of(stack);
        if (cable == LineCable.NONE)
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        BlockPos next = cable.next(level, pos);
        if (next == null || !(level.getBlockEntity(next) instanceof VacuumLineBlockEntity line))
            return InteractionResult.FAIL;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        line.tie(stack.copyWithCount(1));
        stack.consume(1, player);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1.2F, 0.8F);
        return InteractionResult.SUCCESS;
    }

    /** Takes off the cable that is round it. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (cable(state) == LineCable.NONE)
            return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level))
            return InteractionResult.SUCCESS;
        ItemStack cable = LineCable.untie(level, context.getClickedPos());
        if (cable.isEmpty())
            return InteractionResult.FAIL;
        if (context.getPlayer() == null || !context.getPlayer().isCreative())
            CableItem.giveBack(level, context.getClickedPos(), context.getPlayer(), cable);
        IWrenchable.playRemoveSound(level, context.getClickedPos());
        return InteractionResult.SUCCESS;
    }

    /** The cable round what may be a vacuum line. */
    static LineCable cable(BlockState state) {
        return state.getBlock() instanceof VacuumLineBlock ? state.getValue(CABLE) : LineCable.NONE;
    }

    /** Whether the line at that place goes on into another piece on that side. */
    static boolean joins(Level level, BlockPos pos, Direction side) {
        BlockPos there = pos.relative(side);
        return level.isLoaded(there) && isOpenAt(level.getBlockState(pos), side) && isOpenAt(level.getBlockState(there), side.getOpposite());
    }

    /** Only the void strains it, and only a cable has to be followed. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level instanceof ServerLevel server && (level.dimension() == Level.END || cable(state) != LineCable.NONE) ? (in, pos, there, line) -> ((VacuumLineBlockEntity) line).hang(server) : null;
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
        Frost.grow(state, level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // A long run of them would snow like a cloud
        if (random.nextInt(3) == 0)
            Frost.drift(state, level, pos, random);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Whether a run goes on through that block on that side: a line, or a gauge in one. */
    public static boolean isOpenAt(BlockState state, Direction side) {
        if (state.getBlock() instanceof VacuumGaugeBlock)
            return VacuumGaugeBlock.line(state) == side.getAxis();
        return state.getBlock() instanceof VacuumLineBlock && state.getValue(PROPERTY_BY_DIRECTION.get(side));
    }

    /** Whether a vacuum line joins what is at that place on that side of it. */
    public static boolean canConnectTo(BlockGetter level, BlockPos neighbourPos, BlockState neighbour, Direction side) {
        if (neighbour.getBlock() instanceof VacuumLineBlock)
            return true;
        if (neighbour.getBlock() instanceof VacuumGaugeBlock)
            return VacuumGaugeBlock.line(neighbour) == side.getAxis();
        if (neighbour.getBlock() instanceof VacuumPumpBlock)
            return neighbour.getValue(VacuumPumpBlock.FACING).getAxis() == side.getAxis();
        if (neighbour.getBlock() instanceof VacuumRegulatorBlock)
            return neighbour.getValue(VacuumRegulatorBlock.FACING).getAxis() == side.getAxis();
        return level.getBlockEntity(neighbourPos) instanceof PressureHolder holder && holder.opensAt(side.getOpposite());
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
