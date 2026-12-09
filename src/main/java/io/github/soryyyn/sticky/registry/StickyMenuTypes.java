package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyMenuTypes {
    /** The Apiary's screen; the client gets the hive's position with it. */
    public static final ExtendedMenuType<ApiaryMenu, BlockPos> APIARY = Registry.register(BuiltInRegistries.MENU,
        CreateSticky.asResource("apiary"), new ExtendedMenuType<>(ApiaryMenu::new, BlockPos.STREAM_CODEC));

    private StickyMenuTypes() {
    }

    public static void register() {
    }
}
