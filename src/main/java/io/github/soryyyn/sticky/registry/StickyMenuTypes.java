package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.droneport.DroneportMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyMenuTypes {
    /** The Droneport's screen; the client gets the port's position with it. */
    public static final ExtendedMenuType<DroneportMenu, BlockPos> DRONEPORT = Registry.register(BuiltInRegistries.MENU,
        CreateSticky.asResource("droneport"), new ExtendedMenuType<>(DroneportMenu::new, BlockPos.STREAM_CODEC));

    private StickyMenuTypes() {
    }

    public static void register() {
    }
}
