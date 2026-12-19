package io.github.soryyyn.elsewhere.unmaker;

import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Parts on their way out of an Unmaker. What stands on it can take them out, and nothing puts any in. */
public class UnmakerParts implements SidedItemInventory {
    private final List<ItemStack> stacks = new ArrayList<>();
    private final Runnable changed;

    UnmakerParts(Runnable changed) {
        this.changed = changed;
    }

    /** One slot each. A slot that was emptied stays until {@link #forgetTaken()}. */
    List<ItemStack> stacks() {
        return stacks;
    }

    void forgetTaken() {
        stacks.removeIf(ItemStack::isEmpty);
    }

    @Override
    public int getContainerSize() {
        return stacks.size();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < stacks.size())
            stacks.set(slot, stack);
        changed.run();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return IntStream.range(0, stacks.size()).toArray();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    public void setChanged() {
        changed.run();
    }
}
