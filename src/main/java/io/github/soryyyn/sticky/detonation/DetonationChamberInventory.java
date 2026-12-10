package io.github.soryyyn.sticky.detonation;

import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A Detonation Chamber's slots: TNT, the batch to blast (one stack of one thing a blast works on) and what blasts
 * made. From any side TNT and batches go in and the made things come out.
 */
public class DetonationChamberInventory extends ItemStackHandler implements SidedItemInventory {
    public static final int TNT = 0, BATCH = 1, OUTPUT = 2, OUTPUT_SLOTS = 4;
    public static final int SIZE = OUTPUT + OUTPUT_SLOTS;
    private static final int[] ALL = IntStream.range(0, SIZE).toArray();

    private final Runnable changed;
    private final Predicate<ItemStack> blastable;

    public DetonationChamberInventory(Runnable changed, Predicate<ItemStack> blastable) {
        super(SIZE);
        this.changed = changed;
        this.blastable = blastable;
    }

    public static boolean isOutput(int slot) {
        return slot >= OUTPUT && slot < SIZE;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == TNT)
            return stack.is(Items.TNT);
        if (slot == BATCH)
            return !stack.is(Items.TNT) && blastable.test(stack);
        return false;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getMaxStackSize();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return isOutput(slot);
    }

    /** The made things, copied: to try fitting a blast's results in without changing anything. */
    public List<ItemStack> outputs() {
        List<ItemStack> outputs = new ArrayList<>();
        for (int slot = OUTPUT; slot < SIZE; slot++)
            outputs.add(getItem(slot).copy());
        return outputs;
    }

    public void setOutputs(List<ItemStack> outputs) {
        for (int i = 0; i < OUTPUT_SLOTS; i++)
            setItem(OUTPUT + i, outputs.get(i));
    }

    /** Puts stacks into slots (copies, changed in place) if all of them fit, and says whether they did. */
    public static boolean fit(List<ItemStack> slots, List<ItemStack> stacks) {
        List<ItemStack> tried = new ArrayList<>();
        for (ItemStack slot : slots)
            tried.add(slot.copy());
        for (ItemStack stack : stacks) {
            ItemStack left = stack.copy();
            for (int pass = 0; pass < 2 && !left.isEmpty(); pass++)
                for (int i = 0; i < tried.size() && !left.isEmpty(); i++) {
                    ItemStack in = tried.get(i);
                    if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameComponents(in, left)) {
                        int moved = Math.min(left.getCount(), in.getMaxStackSize() - in.getCount());
                        in.grow(moved);
                        left.shrink(moved);
                    } else if (pass == 1 && in.isEmpty()) {
                        tried.set(i, left.copy());
                        left.setCount(0);
                    }
                }
            if (!left.isEmpty())
                return false;
        }
        for (int i = 0; i < slots.size(); i++)
            slots.set(i, tried.get(i));
        return true;
    }

    // saved with each slot's number, so the TNT, the batch and the outputs stay in their slots
    @Override
    public void write(ValueOutput view) {
        NonNullList<ItemStack> all = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        for (int slot = 0; slot < all.size(); slot++)
            all.set(slot, getItem(slot));
        ContainerHelper.saveAllItems(view, all, true);
    }

    @Override
    public void read(ValueInput view) {
        NonNullList<ItemStack> all = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(view, all);
        for (int slot = 0; slot < all.size(); slot++)
            super.setItem(slot, all.get(slot));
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
