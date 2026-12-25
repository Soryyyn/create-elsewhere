package io.github.soryyyn.elsewhere.depths.pressure.canister;

import net.minecraft.core.Direction;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Where one Vacuum Canister stands in a block. A hand can always put one in or take it out; what machines can is up to the block. */
abstract class CanisterSeat extends SimpleContainer implements WorldlyContainer {
    private static final int[] SLOTS = {0};

    CanisterSeat() {
        super(1);
    }

    /** Whether machines can put that one in, once there is room. */
    abstract boolean accepts(ItemStack stack);

    /** Whether machines can take out the one that stands there. */
    abstract boolean gives();

    /** Something was put in or taken out, or may have been. */
    abstract void moved();

    ItemStack canister() {
        return getItem(0);
    }

    ItemStack take() {
        ItemStack canister = removeItemNoUpdate(0);
        setChanged();
        return canister;
    }

    /** One canister off the hand goes in, and the one that stood there comes out. */
    InteractionResult swap(ItemStack hand, Level level, Player player) {
        if (!(hand.getItem() instanceof VacuumCanisterItem))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        ItemStack before = take();
        setItem(0, hand.consumeAndReturn(1, player));
        if (!before.isEmpty())
            player.getInventory().placeItemBackInInventory(before, Prediction.SERVER_ONLY);
        return InteractionResult.SUCCESS;
    }

    InteractionResult takeByHand(Level level, Player player) {
        if (!player.getMainHandItem().isEmpty() || canister().isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide())
            player.setItemInHand(InteractionHand.MAIN_HAND, take());
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return canister().isEmpty() && accepts(stack);
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return gives();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return gives();
    }

    @Override
    public void setChanged() {
        super.setChanged();
        moved();
    }
}
