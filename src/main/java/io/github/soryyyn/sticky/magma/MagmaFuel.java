package io.github.soryyyn.sticky.magma;

import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a Magma Burner makes of what it is fed: how long it heats, in ticks. It eats anything; what it is only changes
 * how long the heat lasts, except a Magma Brulee, which superheats.
 */
public final class MagmaFuel {
    /** How much heat a burner holds: 500 s, like a blaze burner. */
    public static final int MAX = 10000;
    /** Under this much heat left it fades, like a blaze burner. */
    public static final int FADING = 125;
    public static final int JUNK = 100, WOOD = 300, COAL = 600, LAVA = 1200, MAGMA_CREAM = 1800, COAL_BLOCK = 5400;
    /** A Magma Brulee: superheated for 160 s, like a blaze cake. */
    public static final int BRULEE = 3200;
    /** 100 mB of Liquid Magma (in droplets) heats as long as the magma cream it melts from. */
    public static final int MAGMA_DROPLETS = 8100;

    private MagmaFuel() {
    }

    /** How long {@code stack} (one of it) heats a burner. */
    public static int ticks(ItemStack stack) {
        if (stack.is(StickyItems.MAGMA_BRULEE))
            return BRULEE;
        if (stack.is(Items.MAGMA_CREAM))
            return MAGMA_CREAM;
        if (stack.is(Items.LAVA_BUCKET))
            return LAVA;
        if (stack.is(Items.COAL_BLOCK))
            return COAL_BLOCK;
        if (stack.is(ItemTags.COALS))
            return COAL;
        // what else burns in a furnace is wood, near enough: logs, planks, sticks, wooden tools and the like
        if (stack.has(DataComponents.COOKING_FUEL))
            return WOOD;
        return JUNK;
    }

    /** Whether {@code stack} superheats instead of heats. */
    public static boolean superheats(ItemStack stack) {
        return stack.is(StickyItems.MAGMA_BRULEE);
    }
}
