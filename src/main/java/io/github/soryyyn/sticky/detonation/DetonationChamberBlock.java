package io.github.soryyyn.sticky.detonation;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Prediction;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A sealed chamber of sulfur bricks with a window, a sulfur cube living inside. Use a Sulfur Cube Bucket on it to put
 * a cube in and an empty bucket to take it out; TNT and batches go in by hand or from funnels, chutes and hoppers, and
 * what the blasts make comes out the same ways (or into an empty hand).
 */
public class DetonationChamberBlock extends Block implements IBE<DetonationChamberBlockEntity>, IWrenchable,
    ItemInventoryProvider<DetonationChamberBlockEntity> {
    public DetonationChamberBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!(level.getBlockEntity(pos) instanceof DetonationChamberBlockEntity chamber))
            return InteractionResult.PASS;
        if (stack.is(Items.SULFUR_CUBE_BUCKET)) {
            if (level.isClientSide())
                return InteractionResult.SUCCESS;
            if (chamber.hasCube())
                player.sendOverlayMessage(Component.translatable("create_sticky.detonation_chamber.has_cube"));
            else if (!DetonationChamberBlockEntity.grown(stack))
                player.sendOverlayMessage(Component.translatable("create_sticky.detonation_chamber.baby"));
            else if (chamber.putCube(stack)) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_SULFUR_CUBE, SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.BUCKET) && chamber.hasCube()) {
            if (level.isClientSide())
                return InteractionResult.SUCCESS;
            ItemStack bucket = chamber.takeCube();
            if (bucket.isEmpty())
                player.sendOverlayMessage(Component.translatable("create_sticky.detonation_chamber.lit"));
            else {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, bucket));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_SULFUR_CUBE, SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        // TNT and batches by hand: into their slots, as much as fits
        int slot = stack.is(Items.TNT) ? DetonationChamberInventory.TNT : DetonationChamberInventory.BATCH;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        if (!chamber.inventory.canPlaceItem(slot, stack))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        ItemStack in = chamber.inventory.getItem(slot);
        if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(in, stack))
            return InteractionResult.FAIL;
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - in.getCount());
        if (moved <= 0)
            return InteractionResult.FAIL;
        chamber.inventory.setItem(slot, stack.copyWithCount(in.getCount() + moved));
        if (!player.getAbilities().instabuild)
            stack.shrink(moved);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 0.8f);
        return InteractionResult.SUCCESS;
    }

    /** An empty hand takes what the blasts made. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        if (player.isSpectator() || !(level.getBlockEntity(pos) instanceof DetonationChamberBlockEntity chamber))
            return InteractionResult.PASS;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        boolean took = false;
        for (int slot = DetonationChamberInventory.OUTPUT; slot < DetonationChamberInventory.SIZE; slot++) {
            ItemStack made = chamber.inventory.getItem(slot);
            if (made.isEmpty())
                continue;
            player.getInventory().placeItemBackInInventory(made.copy(), Prediction.SERVER_ONLY);
            chamber.inventory.setItem(slot, ItemStack.EMPTY);
            took = true;
        }
        if (took)
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3f, 1);
        return took ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        DetonationChamberBlockEntity chamber, @Nullable Direction side) {
        return chamber.inventory;
    }

    @Override
    public Class<DetonationChamberBlockEntity> getBlockEntityClass() {
        return DetonationChamberBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DetonationChamberBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.DETONATION_CHAMBER;
    }
}
