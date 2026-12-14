package io.github.soryyyn.elsewhere.ooze;

import io.github.soryyyn.elsewhere.gel.GelCubes;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A Cloning Chamber's two slots: a Mysterious Ooze Gel Cube, put in from the top (a funnel), and the copper sheets of
 * the cubes it emptied, for a funnel or hopper on a side to take out.
 */
public class ChamberCubes extends SimpleContainer implements WorldlyContainer {
    public static final int CUBE = 0;
    public static final int SHEETS = 1;
    private static final int[] SLOTS = {CUBE, SHEETS};

    private final Runnable changed;

    ChamberCubes(Runnable changed) {
        super(2);
        this.changed = changed;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        changed.run();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == CUBE && GelCubes.holds(stack, ElsewhereFluids.MYSTERIOUS_OOZE);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return (side == null || side == Direction.UP) && canPlaceItem(slot, stack) && getItem(CUBE).isEmpty();
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SHEETS;
    }
}
