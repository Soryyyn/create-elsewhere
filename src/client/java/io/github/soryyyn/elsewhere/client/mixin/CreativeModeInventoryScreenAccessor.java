package io.github.soryyyn.elsewhere.client.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The creative screen's open tab (a static field: the tab stays open between screens). */
@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeModeInventoryScreenAccessor {
    @Accessor("selectedTab")
    static CreativeModeTab createElsewhere$selectedTab() {
        throw new AssertionError();
    }

    @Accessor("selectedTab")
    static void createElsewhere$setSelectedTab(CreativeModeTab tab) {
        throw new AssertionError();
    }
}
