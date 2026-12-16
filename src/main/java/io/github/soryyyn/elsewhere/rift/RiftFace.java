package io.github.soryyyn.elsewhere.rift;

import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A Rift's slots as machines find them at one side of one of its nine blocks. It tells the Rift where a package went in or
 * out: Create's wrapper round other mods' inventories leaves the side out. It is empty and closed while {@code rift} is
 * null.
 */
final class RiftFace implements SidedItemInventory {
    private static final int[] SLOTS = IntStream.range(0, RiftInventory.SIZE).toArray();

    private final Supplier<@Nullable GloamRiftBlockEntity> rift;
    private final BlockPos block;
    private final @Nullable Direction face;
    /** Vanilla hoppers get the slots without a side and name it only when they ask about a slot. */
    private @Nullable Direction asked;

    private RiftFace(Supplier<@Nullable GloamRiftBlockEntity> rift, BlockPos block, @Nullable Direction face) {
        this.rift = rift;
        this.block = block;
        this.face = face;
    }

    /** All six, by {@link Direction#ordinal}, and one for who comes without a side. */
    static List<SidedItemInventory> of(Supplier<@Nullable GloamRiftBlockEntity> rift, BlockPos block) {
        List<SidedItemInventory> faces = new ArrayList<>();
        for (Direction face : Direction.values())
            faces.add(new RiftFace(rift, block, face));
        faces.add(new RiftFace(rift, block, null));
        return List.copyOf(faces);
    }

    static SidedItemInventory at(List<SidedItemInventory> faces, @Nullable Direction side) {
        return faces.get(side == null ? Direction.values().length : side.ordinal());
    }

    private void change(Consumer<RiftInventory> change) {
        GloamRiftBlockEntity rift = this.rift.get();
        if (rift != null)
            rift.changeFrom(block, face == null ? asked : face, () -> change.accept(rift.inventory));
        asked = null;
    }

    @Override
    public int getContainerSize() {
        return RiftInventory.SIZE;
    }

    @Override
    public ItemStack getItem(int slot) {
        GloamRiftBlockEntity rift = this.rift.get();
        return rift == null ? ItemStack.EMPTY : rift.inventory.getItem(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        change(slots -> slots.setItem(slot, stack));
    }

    @Override
    public void setChanged() {
        change(RiftInventory::setChanged);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getMaxStackSize();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        GloamRiftBlockEntity rift = this.rift.get();
        return rift != null && rift.inventory.canPlaceItem(slot, stack);
    }

    @Override
    public int[] getSlotsForFace(@Nullable Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        asked = side;
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        asked = side;
        GloamRiftBlockEntity rift = this.rift.get();
        return rift != null && rift.inventory.canTakeItemThroughFace(slot, stack, side);
    }
}
