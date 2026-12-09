package io.github.soryyyn.sticky.hive;

import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * An Apiary's slots, in fixed places: its Mechanical Bees, one slot per upgrade, the packages waiting for a bee, and
 * what bees brought in. From the outside (funnels, hoppers, chutes) packages go into the waiting slots and items come
 * out of the arrived ones; bees, upgrades and packages already waiting stay put.
 */
public class ApiaryInventory extends ItemStackHandler implements SidedItemInventory {
    public static final int BEES = 0, BEE_SLOTS = 4;
    public static final int UPGRADES = BEES + BEE_SLOTS;
    public static final int WAITING = UPGRADES + HiveUpgrade.values().length, WAITING_SLOTS = 9;
    public static final int ARRIVED = WAITING + WAITING_SLOTS, ARRIVED_SLOTS = 9;
    public static final int SIZE = ARRIVED + ARRIVED_SLOTS;
    private static final int[] FACE_SLOTS = IntStream.range(WAITING, SIZE).toArray();

    private final Runnable changed;

    public ApiaryInventory(Runnable changed) {
        super(SIZE);
        this.changed = changed;
    }

    public static boolean isBee(int slot) {
        return slot >= BEES && slot < BEES + BEE_SLOTS;
    }

    public static boolean isWaiting(int slot) {
        return slot >= WAITING && slot < WAITING + WAITING_SLOTS;
    }

    public static boolean isArrived(int slot) {
        return slot >= ARRIVED && slot < ARRIVED + ARRIVED_SLOTS;
    }

    /** The upgrade slot {@code slot} is, if it is one. */
    public static @Nullable HiveUpgrade upgradeSlot(int slot) {
        int index = slot - UPGRADES;
        return index >= 0 && index < HiveUpgrade.values().length ? HiveUpgrade.values()[index] : null;
    }

    public static int slotOf(HiveUpgrade upgrade) {
        return UPGRADES + upgrade.ordinal();
    }

    /** Bees, upgrades and the arrived slots hold one kind of thing each; the arrived slots only fill from bees. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (isBee(slot))
            return stack.is(StickyItems.MECHANICAL_BEE);
        HiveUpgrade upgrade = upgradeSlot(slot);
        if (upgrade != null)
            return stack.is(upgrade.item());
        return isWaiting(slot) && PackageItem.isPackage(stack);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getMaxStackSize();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return FACE_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return isWaiting(slot) && PackageItem.isPackage(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return isArrived(slot);
    }

    // saved with each slot's number: Create's ItemStackHandler saves only the filled slots and loads them from slot 0
    // on, which would move upgrades into bee slots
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
            setItem(slot, all.get(slot));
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

    /** Puts what fits of {@code stack} into the arrived slots; returns what is left. */
    public ItemStack arrive(ItemStack stack) {
        ItemStack left = stack.copy();
        for (int pass = 0; pass < 2 && !left.isEmpty(); pass++)
            for (int slot = ARRIVED; slot < ARRIVED + ARRIVED_SLOTS && !left.isEmpty(); slot++) {
                ItemStack in = getItem(slot);
                if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameComponents(in, left)) {
                    int moved = Math.min(left.getCount(), in.getMaxStackSize() - in.getCount());
                    if (moved > 0) {
                        setItem(slot, in.copyWithCount(in.getCount() + moved));
                        left.shrink(moved);
                    }
                } else if (pass == 1 && in.isEmpty()) {
                    int moved = Math.min(left.getCount(), left.getMaxStackSize());
                    setItem(slot, left.copyWithCount(moved));
                    left.shrink(moved);
                }
            }
        return left;
    }

    /** Puts {@code box} into a free waiting slot; false if there is none. */
    public boolean wait(ItemStack box) {
        for (int slot = WAITING; slot < WAITING + WAITING_SLOTS; slot++)
            if (getItem(slot).isEmpty()) {
                setItem(slot, box);
                return true;
            }
        return false;
    }

    public boolean hasWaitingRoom() {
        for (int slot = WAITING; slot < WAITING + WAITING_SLOTS; slot++)
            if (getItem(slot).isEmpty())
                return true;
        return false;
    }

    /** Mechanical Bees in their slots (at home). */
    public int bees() {
        int count = 0;
        for (int slot = BEES; slot < BEES + BEE_SLOTS; slot++)
            if (getItem(slot).is(StickyItems.MECHANICAL_BEE))
                count++;
        return count;
    }

    /** Takes a bee out of its slot to fly; false with none home. */
    public boolean takeBee() {
        for (int slot = BEES + BEE_SLOTS - 1; slot >= BEES; slot--)
            if (getItem(slot).is(StickyItems.MECHANICAL_BEE)) {
                setItem(slot, ItemStack.EMPTY);
                return true;
            }
        return false;
    }

    /** A bee back home: into a free bee slot; false if every slot is taken. */
    public boolean putBee() {
        for (int slot = BEES; slot < BEES + BEE_SLOTS; slot++)
            if (getItem(slot).isEmpty()) {
                setItem(slot, new ItemStack(StickyItems.MECHANICAL_BEE));
                return true;
            }
        return false;
    }

    /** The upgrades fitted, as a mask of {@link HiveUpgrade#bit()}. */
    public int upgrades() {
        int mask = 0;
        for (HiveUpgrade upgrade : HiveUpgrade.values())
            if (getItem(slotOf(upgrade)).is(upgrade.item()))
                mask |= upgrade.bit();
        return mask;
    }
}
