package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportMenu;
import io.github.soryyyn.elsewhere.gullet.GulletMenu;
import io.github.soryyyn.elsewhere.siphon.SiphonMenu;
import io.github.soryyyn.elsewhere.tether.TetherLinksMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ElsewhereMenuTypes {
    /** The Droneport's screen; the client gets the port's position with it. */
    public static final ExtendedMenuType<DroneportMenu, BlockPos> DRONEPORT = Registry.register(BuiltInRegistries.MENU,
        CreateElsewhere.asResource("droneport"), new ExtendedMenuType<>(DroneportMenu::new, BlockPos.STREAM_CODEC));
    /** A Gloam Gullet's screen; the client gets its front's position with it. */
    public static final ExtendedMenuType<GulletMenu, BlockPos> GLOAM_GULLET = Registry.register(BuiltInRegistries.MENU,
        CreateElsewhere.asResource("gloam_gullet"), new ExtendedMenuType<>(GulletMenu::new, BlockPos.STREAM_CODEC));

    /** A Gloam Siphon's screen; the client gets its exit's position with it. */
    public static final ExtendedMenuType<SiphonMenu, BlockPos> GLOAM_SIPHON = Registry.register(BuiltInRegistries.MENU,
        CreateElsewhere.asResource("gloam_siphon"), new ExtendedMenuType<>(SiphonMenu::new, BlockPos.STREAM_CODEC));

    /** A Gloam Tether's links page. */
    public static final MenuType<TetherLinksMenu> TETHER_LINKS = Registry.register(BuiltInRegistries.MENU,
        CreateElsewhere.asResource("tether_links"), new MenuType<>(TetherLinksMenu::new, FeatureFlags.VANILLA_SET));

    private ElsewhereMenuTypes() {
    }

    public static void register() {
    }
}
