package io.github.soryyyn.sticky.magma;

import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Where funnels, chutes, belts and hoppers put what a Magma Burner eats: one slot it takes only what passes its filter
 * and what it has room for. Heating, one item at a time, burnt on the next tick; dispersing, a stack it destroys one a
 * second. Nothing comes back out.
 */
public class MagmaBurnerFeed extends ItemStackHandler implements SidedItemInventory {
    private static final int[] SLOTS = {0};
    private final MagmaBurnerBlockEntity burner;

    public MagmaBurnerFeed(MagmaBurnerBlockEntity burner) {
        super(1);
        this.burner = burner;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty() || !burner.passesFilter(stack))
            return false;
        ItemStack in = getItem(slot);
        if (burner.mode() == MagmaBurnerMode.DISPERSE)
            return in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack);
        return in.isEmpty() && burner.fits(stack);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return burner.mode() == MagmaBurnerMode.DISPERSE ? stack.getMaxStackSize() : 1;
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
        return false;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        burner.setChanged();
    }
}
