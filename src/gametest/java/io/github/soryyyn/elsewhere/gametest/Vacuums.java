package io.github.soryyyn.elsewhere.gametest;

import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Items and blocks with vacuum in them, for the tests. */
final class Vacuums {
    private Vacuums() {
    }

    /** One that holds so much of that strength. */
    static ItemStack item(Block block, int strength, double amount) {
        ItemStack item = new ItemStack(block);
        if (amount > 0)
            item.set(ElsewhereDataComponents.STORED_VACUUM, new Held.Stored(strength, amount));
        return item;
    }

    /** Puts so much of that strength into the block there, as when it is placed from such an item. */
    static void put(Level level, BlockPos at, int strength, double amount) {
        level.getBlockEntity(at).applyComponentsFromItemStack(item(level.getBlockState(at).getBlock(), strength, amount));
    }
}
