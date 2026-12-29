package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The Stabilized Matter in a machine that pays with it. Machines can put it in, only a hand takes it out. */
public class MatterSlot extends SimpleContainer implements WorldlyContainer {
    private static final int[] SLOTS = {0};
    private final Runnable changed;

    public MatterSlot(Runnable changed) {
        super(1);
        this.changed = changed;
    }

    public int pieces() {
        return getItem(0).getCount();
    }

    /** Puts in as many pieces as fit and says how many that were. */
    public int load(ItemStack stack) {
        return stack.getCount() - addItem(stack.copy()).getCount();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(ElsewhereItems.STABILIZED_MATTER);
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
        changed.run();
    }
}
