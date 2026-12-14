package io.github.soryyyn.elsewhere.droneport;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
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
 * The Droneport: a brass casing with slim windows all round, through which its wax and the drone docked on the pad
 * show. The drones go in and out through the hatch on top, its two flaps swinging up and out; the modules plug into
 * the rim round the hatch (the Blaze Module left, the Chorus Module at the back, the Compass Module right, seen from
 * the front). The front faces whoever placed it. Right-click opens its screen; Wax Drones, modules, Molten Wax buckets
 * and name tags go in by hand too.
 */
public class DroneportBlock extends Block implements IBE<DroneportBlockEntity>, IWrenchable,
    ItemInventoryProvider<DroneportBlockEntity>, FluidInventoryProvider<DroneportBlockEntity> {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty BLAZE_MODULE = BooleanProperty.create("blaze_module");
    public static final BooleanProperty CHORUS_MODULE = BooleanProperty.create("chorus_module");
    public static final BooleanProperty COMPASS_MODULE = BooleanProperty.create("compass_module");

    public DroneportBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(BLAZE_MODULE, false).setValue(CHORUS_MODULE, false)
            .setValue(COMPASS_MODULE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BLAZE_MODULE, CHORUS_MODULE, COMPASS_MODULE);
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
        // a port item renamed in an anvil names the port
        if (!level.isClientSide() && stack.has(DataComponents.CUSTOM_NAME))
            withBlockEntityDo(level, pos, port -> port.setAddress(stack.getHoverName().getString()));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        return onBlockEntityUseItemOn(level, pos, port -> port.useItem(player, hand, stack));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        if (player.isSpectator())
            return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DroneportBlockEntity port)
            player.openMenu(port);
        return InteractionResult.SUCCESS;
    }

    /** Hatch events from the server ({@link DroneportBlockEntity#signal}) go to the port, for its renderer. */
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int param) {
        return level.getBlockEntity(pos) instanceof DroneportBlockEntity port && port.triggerEvent(event, param);
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        DroneportBlockEntity port, @Nullable Direction side) {
        return port.inventory;
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        DroneportBlockEntity port, @Nullable Direction side) {
        return port.wax();
    }

    @Override
    public Class<DroneportBlockEntity> getBlockEntityClass() {
        return DroneportBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DroneportBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.DRONEPORT;
    }
}
