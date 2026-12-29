package io.github.soryyyn.elsewhere.depths.pressure.voidport;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.block.NeighborUpdateListeningBlock;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A steel tunnel over a belt with a door at each end, along the belt, and with a Vacuum Line on its roof. Like Create's Belt Tunnels it stands
 * only on a level belt, and drops when that is gone.
 */
public class VoidportBlock extends Block implements IBE<VoidportBlockEntity>, ItemInventoryProvider<VoidportBlockEntity>, NeighborUpdateListeningBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape ALONG_X = Shapes.or(box(0, -5, 0, 16, 16, 2), box(0, -5, 14, 16, 16, 16), box(0, 10, 0, 16, 16, 16));
    private static final VoxelShape ALONG_Z = Shapes.or(box(0, -5, 0, 2, 16, 16), box(14, -5, 0, 16, 16, 16), box(0, 10, 0, 16, 16, 16));
    /** Opens the screen to name one. The client sets it. */
    public static Consumer<VoidportBlockEntity> naming = voidport -> {
    };

    public VoidportBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return along(defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis()), context.getLevel().getBlockState(context.getClickedPos().below()));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos besidePos,
        BlockState beside, RandomSource random) {
        return side == Direction.DOWN ? along(state, beside) : state;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(AllBlocks.BELT) && below.getValue(BeltBlock.SLOPE) == BeltSlope.HORIZONTAL;
    }

    @Override
    public void neighborUpdate(BlockState state, Level level, BlockPos pos, Block source, BlockPos from, boolean moved) {
        if (!level.isClientSide() && from.equals(pos.below()) && !canSurvive(state, level, pos))
            level.destroyBlock(pos, true);
    }

    private static BlockState along(BlockState state, BlockState below) {
        return below.is(AllBlocks.BELT) ? state.setValue(AXIS, below.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis()) : state;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
            ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (!stack.is(ElsewhereItems.STABILIZED_MATTER) || !(level.getBlockEntity(pos) instanceof VoidportBlockEntity voidport))
            return stack.getItem() instanceof BlockItem ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        int put = voidport.load(stack);
        if (put == 0)
            return InteractionResult.CONSUME;
        stack.consume(put, player);
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.7F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof VoidportBlockEntity voidport))
            return InteractionResult.PASS;
        if (!player.isShiftKeyDown()) {
            if (level.isClientSide())
                naming.accept(voidport);
            return InteractionResult.SUCCESS;
        }
        if (voidport.pieces() == 0)
            return InteractionResult.PASS;
        if (!level.isClientSide())
            player.getInventory().placeItemBackInInventory(voidport.unload(), Prediction.SERVER_ONLY);
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, VoidportBlockEntity voidport, @Nullable Direction side) {
        return voidport.matter();
    }

    @Override
    public Class<VoidportBlockEntity> getBlockEntityClass() {
        return VoidportBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VoidportBlockEntity> getBlockEntityType() {
        return PressureMachines.VOIDPORT_ENTITY;
    }
}
