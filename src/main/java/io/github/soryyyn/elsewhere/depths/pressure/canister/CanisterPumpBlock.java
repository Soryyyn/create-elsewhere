package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.api.equipment.goggles.IProxyHoveringInformation;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * An open frame, two blocks tall. A Vacuum Canister stands in the lower one, the hood that comes down on it hangs in the upper one. Vacuum
 * lines join it low at the back and on top.
 */
public class CanisterPumpBlock extends Block implements IBE<CanisterPumpBlockEntity>, IWrenchable, ItemInventoryProvider<CanisterPumpBlockEntity>,
    IProxyHoveringInformation {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final Map<Direction, VoxelShape> LOWER = Shapes.rotateHorizontal(
        Shapes.or(Block.box(0, 0, 0, 16, 2.5, 16), Block.box(2, 2.5, 2, 14, 3.5, 14), Block.box(0, 2.5, 14, 16, 16, 16)));
    private static final Map<Direction, VoxelShape> UPPER = Shapes.rotateHorizontal(
        Shapes.or(Block.box(0, 0, 14, 16, 9, 16), Block.box(0, 9, 0, 16, 16, 16)));
    private static final VoxelShape CANISTER = Block.box(2.4, 3.5, 2.4, 13.6, 16, 13.6);

    public CanisterPumpBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    private static boolean isLower(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    /** Where its lower half is. */
    private static BlockPos foot(BlockPos pos, BlockState state) {
        return isLower(state) ? pos : pos.below();
    }

    private static @Nullable CanisterPumpBlockEntity pump(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(foot(pos, state)) instanceof CanisterPumpBlockEntity pump ? pump : null;
    }

    /** Whether a Canister Pump glued to nothing on that side takes its other half, or what it stands on, along. */
    public static boolean isAttached(BlockState state, Direction side) {
        return side == Direction.DOWN || side == Direction.UP && isLower(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = (isLower(state) ? LOWER : UPPER).get(state.getValue(FACING));
        return isLower(state) && pump(level, pos, state) instanceof CanisterPumpBlockEntity pump && !pump.canister().isEmpty() ? Shapes.or(shape, CANISTER) : shape;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (!context.getLevel().isInsideBuildHeight(above.getY()) || !context.getLevel().getBlockState(above).canBeReplaced(context))
            return null;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        level.setBlockAndUpdate(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (direction == (isLower(state) ? Direction.UP : Direction.DOWN))
            return neighbour.is(this) && isLower(neighbour) != isLower(state) ? state : Blocks.AIR.defaultBlockState();
        if (pump(level, pos, state) instanceof CanisterPumpBlockEntity pump)
            pump.lookAgain();
        return state;
    }

    /** Only the lower half drops the machine, so that goes without a drop when the player who breaks the upper one gets none. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos foot = foot(pos, state);
        if (!level.isClientSide() && !isLower(state) && (player.preventsBlockDrops() || !player.hasCorrectToolForDrops(state))
            && level.getBlockState(foot).is(this)) {
            level.setBlock(foot, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
            level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, foot, getId(state));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Direction facing = getRotatedBlockState(state, context.getClickedFace()).getValue(FACING);
        if (facing == state.getValue(FACING))
            return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos foot = foot(context.getClickedPos(), state);
        for (BlockPos half : new BlockPos[] {foot, foot.above()})
            if (level.getBlockState(half).is(this))
                level.setBlockAndUpdate(half, level.getBlockState(half).setValue(FACING, facing));
        IWrenchable.playRotateSound(level, context.getClickedPos());
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockPos foot = foot(context.getClickedPos(), state);
        BlockState lower = context.getLevel().getBlockState(foot);
        return !lower.is(this) || context.getPlayer() == null ? InteractionResult.PASS : IWrenchable.super.onSneakWrenched(lower,
            new UseOnContext(context.getPlayer(), context.getHand(), new BlockHitResult(context.getClickLocation(), context.getClickedFace(), foot, false)));
    }

    /** One canister off the hand goes in, and the one that stood there comes out. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (!(stack.getItem() instanceof VacuumCanisterItem) || !(pump(level, pos, state) instanceof CanisterPumpBlockEntity pump))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        ItemStack before = pump.take();
        pump.put(stack.consumeAndReturn(1, player));
        if (!before.isEmpty())
            player.getInventory().placeItemBackInInventory(before, Prediction.SERVER_ONLY);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !(pump(level, pos, state) instanceof CanisterPumpBlockEntity pump) || pump.canister().isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide())
            player.setItemInHand(InteractionHand.MAIN_HAND, pump.take());
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, CanisterPumpBlockEntity pump, @Nullable Direction side) {
        return pump.seat();
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return foot(pos, state);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isLower(state) ? new CanisterPumpBlockEntity(pos, state) : new CanisterPumpHeadBlockEntity(pos, state);
    }

    @Override
    public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state, BlockEntityType<S> type) {
        return isLower(state) ? IBE.super.getTicker(level, state, type) : null;
    }

    @Override
    public Class<CanisterPumpBlockEntity> getBlockEntityClass() {
        return CanisterPumpBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CanisterPumpBlockEntity> getBlockEntityType() {
        return PressureBlocks.CANISTER_PUMP_ENTITY;
    }
}
