package io.github.soryyyn.sticky.hive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public class ApiaryBlock extends Block implements IBE<ApiaryBlockEntity>, IWrenchable,
    ItemInventoryProvider<ApiaryBlockEntity>, FluidInventoryProvider<ApiaryBlockEntity> {

    public ApiaryBlock(Properties properties) {
        super(properties);
    }

    /** Through the glass you see the honey, not the faces between the blocks of one apiary. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return adjacent.is(this) || super.skipRendering(state, adjacent, direction);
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
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (oldState.getBlock() == state.getBlock() || movedByPiston)
            return;
        withBlockEntityDo(level, pos, ApiaryBlockEntity::queueConnectivityUpdate);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, hive -> hive.useItem(player, hand, stack));
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        ApiaryBlockEntity hive, @Nullable Direction side) {
        ApiaryBlockEntity controller = hive.getControllerBE();
        return controller == null ? null : controller.inventory;
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        ApiaryBlockEntity hive, @Nullable Direction side) {
        ApiaryBlockEntity controller = hive.getControllerBE();
        return controller == null ? null : controller.honey();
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
