package io.github.soryyyn.sticky.hive;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * The Apiary: a wooden hive with frosted glass front and back, through which its honey and frames show (the frames
 * stand inside, the Blaze Frame left, the Chorus Frame in the middle, the Compass Frame right, seen from the front);
 * the bees leave through the top. The front faces whoever placed it. Right-click opens its screen; Mechanical Bees,
 * frames, honey and name tags go in by hand too.
 */
public class ApiaryBlock extends Block implements IBE<ApiaryBlockEntity>, IWrenchable,
    ItemInventoryProvider<ApiaryBlockEntity>, FluidInventoryProvider<ApiaryBlockEntity> {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty BLAZE_FRAME = BooleanProperty.create("blaze_frame");
    public static final BooleanProperty CHORUS_FRAME = BooleanProperty.create("chorus_frame");
    public static final BooleanProperty COMPASS_FRAME = BooleanProperty.create("compass_frame");

    public ApiaryBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(BLAZE_FRAME, false).setValue(CHORUS_FRAME, false)
            .setValue(COMPASS_FRAME, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BLAZE_FRAME, CHORUS_FRAME, COMPASS_FRAME);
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
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        // a hive item renamed in an anvil names the hive
        if (!level.isClientSide() && stack.has(DataComponents.CUSTOM_NAME))
            withBlockEntityDo(level, pos, hive -> hive.setAddress(stack.getHoverName().getString()));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        return onBlockEntityUseItemOn(level, pos, hive -> hive.useItem(player, hand, stack));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        if (player.isSpectator())
            return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ApiaryBlockEntity hive)
            player.openMenu(hive);
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        ApiaryBlockEntity hive, @Nullable Direction side) {
        return hive.inventory;
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        ApiaryBlockEntity hive, @Nullable Direction side) {
        return hive.honey();
    }

    @Override
    public Class<ApiaryBlockEntity> getBlockEntityClass() {
        return ApiaryBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ApiaryBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.APIARY;
    }
}
