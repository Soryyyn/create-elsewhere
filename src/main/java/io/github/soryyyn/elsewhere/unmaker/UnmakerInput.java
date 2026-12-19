package io.github.soryyyn.elsewhere.unmaker;

import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import java.util.function.Predicate;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What waits in an Unmaker, one stack: only what it can take apart. Nothing pulls it out again. */
public class UnmakerInput extends ItemStackHandler implements SidedItemInventory {
    private static final int[] SLOTS = {0};
    private final Predicate<ItemStack> takes;
    private final Runnable changed;

    UnmakerInput(Predicate<ItemStack> takes, Runnable changed) {
        this.takes = takes;
        this.changed = changed;
    }

    public ItemStack stack() {
        return getItem(0);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return takes.test(stack);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getMaxStackSize();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.UP && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, stack);
        changed.run();
    }

    @Override
    public void setChanged() {
        changed.run();
    }
}
