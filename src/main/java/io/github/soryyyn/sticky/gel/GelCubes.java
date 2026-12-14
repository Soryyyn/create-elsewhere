package io.github.soryyyn.sticky.gel;

import com.zurrtum.create.AllFluidItemInventory;
import com.zurrtum.create.AllItems;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * Gel Cubes: a slime skin in a copper frame that holds a fluid as an item, filled by a spout and emptied by an item
 * drain, a bucket at a time. Create finds their fluid through {@link AllFluidItemInventory}, as it finds a bucket's.
 */
public final class GelCubes {
    /** The copper sheets in an Empty Gel Cube's recipe, given back when the skin pops. */
    public static final int SHEETS = 4;

    private GelCubes() {
    }

    public static void register() {
        AllFluidItemInventory.Entry entry = new AllFluidItemInventory.Entry(GelCubeFluidInventory::new);
        AllFluidItemInventory.ALL.put(StickyItems.EMPTY_GEL_CUBE, entry);
        AllFluidItemInventory.ALL.put(StickyItems.GEL_CUBE, entry);
    }

    public static ItemStack filled(GelContents contents) {
        ItemStack cube = new ItemStack(StickyItems.GEL_CUBE);
        cube.set(StickyDataComponents.GEL_CONTENTS, contents);
        return cube;
    }

    /** Whether {@code stack} is a Gel Cube of {@code fluid}. */
    public static boolean holds(ItemStack stack, Fluid fluid) {
        GelContents contents = stack.is(StickyItems.GEL_CUBE) ? stack.get(StickyDataComponents.GEL_CONTENTS) : null;
        return contents != null && contents.fluid().value().isSame(fluid);
    }

    /** The cube with one bucket less, or its copper sheets if that was the last. */
    public static ItemStack takeBucket(ItemStack cube) {
        GelContents contents = cube.get(StickyDataComponents.GEL_CONTENTS);
        return contents == null || contents.buckets() <= 1 ? popped() : filled(contents.withBuckets(contents.buckets() - 1));
    }

    /** What is left of a cube when its last bucket is taken: the slime is gone, the copper comes back. */
    public static ItemStack popped() {
        return new ItemStack(AllItems.COPPER_SHEET, SHEETS);
    }
}
