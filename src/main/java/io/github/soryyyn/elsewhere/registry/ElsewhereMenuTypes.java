package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ElsewhereMenuTypes {
    /** The Droneport's screen; the client gets the port's position with it. */
    public static final ExtendedMenuType<DroneportMenu, BlockPos> DRONEPORT = Registry.register(BuiltInRegistries.MENU,
        CreateElsewhere.asResource("droneport"), new ExtendedMenuType<>(DroneportMenu::new, BlockPos.STREAM_CODEC));

    private ElsewhereMenuTypes() {
    }

    public static void register() {
    }
}
