package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A shelf for one Vacuum Canister, open on all four sides. Lines join it on top and below, and what they draw comes out of the canister. */
public class CanisterRackBlock extends Block implements IBE<CanisterRackBlockEntity>, IWrenchable, ItemInventoryProvider<CanisterRackBlockEntity> {
    /** The side the level of its canister is on. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty CANISTER = BooleanProperty.create("canister");
    public static final IntegerProperty FILL = VacuumCanisterBlock.FILL;
    private static final VoxelShape SHELF = Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(0, 14.8, 0, 16, 16, 16), Block.box(0, 2, 0, 2, 14.8, 2),
        Block.box(14, 2, 0, 16, 14.8, 2), Block.box(0, 2, 14, 2, 14.8, 16), Block.box(14, 2, 14, 16, 14.8, 16));
    private static final VoxelShape WITH_CANISTER = Shapes.or(SHELF, Block.box(2.4, 2, 2.4, 13.6, 14.8, 13.6));

    public CanisterRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(CANISTER, false).setValue(FILL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CANISTER, FILL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(CANISTER) ? WITH_CANISTER : SHELF;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof CanisterRackBlockEntity rack ? rack.seat.swap(stack, level, player) : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof CanisterRackBlockEntity rack ? rack.seat.takeByHand(level, player) : InteractionResult.PASS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, CanisterRackBlockEntity rack, @Nullable Direction side) {
        return rack.seat();
    }

    @Override
    public Class<CanisterRackBlockEntity> getBlockEntityClass() {
        return CanisterRackBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CanisterRackBlockEntity> getBlockEntityType() {
        return PressureBlocks.CANISTER_RACK_ENTITY;
    }
}
