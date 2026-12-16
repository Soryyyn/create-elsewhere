package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Gullet's slots, for packages only: what waits to be sent, then what arrived. Belts, funnels, hoppers and
 * chutes put packages into the waiting slots and take them out of the arrived ones, so a Gullet set to both never sends back what it received.
 */
public class GulletInventory extends ItemStackHandler implements SidedItemInventory {
    public static final int WAITING = 0, WAITING_SLOTS = 9;
    public static final int ARRIVED = WAITING + WAITING_SLOTS, ARRIVED_SLOTS = 9;
    public static final int SIZE = ARRIVED + ARRIVED_SLOTS;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final BooleanSupplier sends, ready;
    private final Runnable changed;

    /** @param ready whether machines may put a package in now */
    public GulletInventory(BooleanSupplier sends, BooleanSupplier ready, Runnable changed) {
        super(SIZE);
        this.sends = sends;
        this.ready = ready;
        this.changed = changed;
    }

    private static boolean isWaiting(int slot) {
        return slot < ARRIVED;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isWaiting(slot) && sends.getAsBoolean() && PackageItem.isPackage(stack)
            && (PlayerAddress.name(PackageItem.getAddress(stack)) == null || hasRoomForPlayers());
    }

    /** The last free slot stays for packages to other Gullets: one for a player who is away can wait for long. */
    public boolean hasRoomForPlayers() {
        return freeWaiting() > 1;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getMaxStackSize();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    /** Machines come from a side; without one it is the Gullet itself, which also takes thrown packages while it is busy. */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return (side == null || ready.getAsBoolean()) && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return !isWaiting(slot);
    }

    // saved with each slot's number: Create's ItemStackHandler saves only the filled slots and loads them from slot 0
    // on, which would turn arrived items into waiting ones
    @Override
    public void write(ValueOutput view) {
        NonNullList<ItemStack> all = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        for (int slot = 0; slot < SIZE; slot++)
            all.set(slot, getItem(slot));
        ContainerHelper.saveAllItems(view, all, true);
    }

    @Override
    public void read(ValueInput view) {
        NonNullList<ItemStack> all = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(view, all);
        for (int slot = 0; slot < SIZE; slot++)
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

    /** The slots that hold something to send, first to last. */
    public List<Integer> waitingSlots() {
        return IntStream.range(WAITING, ARRIVED).filter(slot -> !getItem(slot).isEmpty()).boxed().toList();
    }

    public List<Integer> arrivedSlots() {
        return IntStream.range(ARRIVED, SIZE).filter(slot -> !getItem(slot).isEmpty()).boxed().toList();
    }

    /** The slots that hold a package for a player. */
    public List<Integer> slotsForPlayers() {
        return waitingSlots().stream().filter(slot -> PlayerAddress.name(PackageItem.getAddress(getItem(slot))) != null)
            .toList();
    }

    public int freeWaiting() {
        return WAITING_SLOTS - waitingSlots().size();
    }

    /** Leaves {@code left} in a waiting slot; once it is empty the ones behind it move up, so the first in goes first. */
    public void sent(int slot, ItemStack left) {
        setItem(slot, left);
        if (!left.isEmpty())
            return;
        for (int to = slot; to < ARRIVED - 1; to++)
            setItem(to, getItem(to + 1));
        setItem(ARRIVED - 1, ItemStack.EMPTY);
    }

    /** Puts what fits of {@code stack} into the arrived slots; returns what is left. */
    public ItemStack arrive(ItemStack stack) {
        ItemStack left = stack.copy();
        for (int slot = ARRIVED; slot < SIZE && !left.isEmpty(); slot++) {
            ItemStack in = getItem(slot);
            if (!in.isEmpty() && ItemStack.isSameItemSameComponents(in, left)) {
                int moved = Math.min(left.getCount(), in.getMaxStackSize() - in.getCount());
                if (moved > 0) {
                    setItem(slot, in.copyWithCount(in.getCount() + moved));
                    left.shrink(moved);
                }
            }
        }
        for (int slot = ARRIVED; slot < SIZE && !left.isEmpty(); slot++)
            if (getItem(slot).isEmpty()) {
                setItem(slot, left.copy());
                left = ItemStack.EMPTY;
            }
        return left;
    }

    /** Whether every arrived slot holds something. */
    public boolean isFull() {
        for (int slot = ARRIVED; slot < SIZE; slot++)
            if (getItem(slot).isEmpty())
                return false;
        return true;
    }

    public int count(boolean waiting) {
        int count = 0;
        for (int slot = waiting ? WAITING : ARRIVED; slot < (waiting ? ARRIVED : SIZE); slot++)
            count += getItem(slot).getCount();
        return count;
    }
}
