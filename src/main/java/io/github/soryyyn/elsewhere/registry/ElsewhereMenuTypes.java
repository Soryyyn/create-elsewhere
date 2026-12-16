package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportMenu;
import io.github.soryyyn.elsewhere.gullet.GulletMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ElsewhereMenuTypes {
    /** The Droneport's screen; the client gets the port's position with it. */
    public static final ExtendedMenuType<DroneportMenu, BlockPos> DRONEPORT = Registry.register(BuiltInRegistries.MENU,
        CreateElsewhere.asResource("droneport"), new ExtendedMenuType<>(DroneportMenu::new, BlockPos.STREAM_CODEC));
    /** A Gloam Gullet's screen; the client gets its front's position with it. */
    public static final ExtendedMenuType<GulletMenu, BlockPos> GLOAM_GULLET = Registry.register(BuiltInRegistries.MENU,
        CreateElsewhere.asResource("gloam_gullet"), new ExtendedMenuType<>(GulletMenu::new, BlockPos.STREAM_CODEC));

    private ElsewhereMenuTypes() {
    }

    public static void register() {
    }
}
