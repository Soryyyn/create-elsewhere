package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** A block that keeps its vacuum when it is mined: a bar on the item shows how full it is. */
public class VacuumHolderItem extends BlockItem {
    private static final int BAR = 13, BAR_COLOR = 0xA9C4DE;

    private final float capacity;

    public VacuumHolderItem(Block block, Properties properties, float capacity) {
        super(block, properties);
        this.capacity = capacity;
    }

    /** From 0 to 1. */
    private float filled(ItemStack stack) {
        Held held = new Held();
        held.read(stack, ElsewhereDataComponents.STORED_PRESSURE, Held.BOTTOM, capacity);
        return (float) Mth.clamp(held.amount() / capacity, 0, 1);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return filled(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, Math.round(BAR * filled(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }
}
