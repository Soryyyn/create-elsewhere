package io.github.soryyyn.elsewhere.gullet;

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
 * A Gullet's slots as machines find them at one side of one of its nine blocks. It tells the Gullet where a package went in:
 * Create's wrapper round other mods' inventories leaves the side out. The underside takes none. It is
 * empty and closed while {@code gullet} is null.
 */
final class GulletFace implements SidedItemInventory {
    private static final int[] SLOTS = IntStream.range(0, GulletInventory.SIZE).toArray();

    private final Supplier<@Nullable GloamGulletBlockEntity> gullet;
    private final BlockPos block;
    private final @Nullable Direction face;
    /** Vanilla hoppers get the slots without a side and name it only when they ask about a slot. */
    private @Nullable Direction asked;

    private GulletFace(Supplier<@Nullable GloamGulletBlockEntity> gullet, BlockPos block, @Nullable Direction face) {
        this.gullet = gullet;
        this.block = block;
        this.face = face;
    }

    /** All six, by {@link Direction#ordinal}, and one for who comes without a side. */
    static List<SidedItemInventory> of(Supplier<@Nullable GloamGulletBlockEntity> gullet, BlockPos block) {
        List<SidedItemInventory> faces = new ArrayList<>();
        for (Direction face : Direction.values())
            faces.add(new GulletFace(gullet, block, face));
        faces.add(new GulletFace(gullet, block, null));
        return List.copyOf(faces);
    }

    static SidedItemInventory at(List<SidedItemInventory> faces, @Nullable Direction side) {
        return faces.get(side == null ? Direction.values().length : side.ordinal());
    }

    private void change(Consumer<GulletInventory> change) {
        GloamGulletBlockEntity gullet = this.gullet.get();
        if (gullet != null)
            gullet.changeFrom(block, face == null ? asked : face, () -> change.accept(gullet.inventory));
        asked = null;
    }

    @Override
    public int getContainerSize() {
        return GulletInventory.SIZE;
    }

    @Override
    public ItemStack getItem(int slot) {
        GloamGulletBlockEntity gullet = this.gullet.get();
        return gullet == null ? ItemStack.EMPTY : gullet.inventory.getItem(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        change(slots -> slots.setItem(slot, stack));
    }

    @Override
    public void setChanged() {
        change(GulletInventory::setChanged);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getMaxStackSize();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        GloamGulletBlockEntity gullet = this.gullet.get();
        return gullet != null && face != Direction.DOWN && gullet.inventory.canPlaceItem(slot, stack);
    }

    @Override
    public int[] getSlotsForFace(@Nullable Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        asked = side;
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }
}
