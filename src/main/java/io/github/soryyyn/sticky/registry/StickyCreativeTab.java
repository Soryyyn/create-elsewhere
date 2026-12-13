package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.CreateSticky;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** The mod's creative tab, in two sections, each under a banner of its own (CreativeBanner): honey, then ooze. */
public final class StickyCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateSticky.asResource("create_sticky"));

    /** Honey and wax, in the order you use them. */
    public static final List<ItemLike> HONEY = List.of(
        // the Droneport and what goes in it
        StickyItems.DRONEPORT, StickyItems.WAX_DRONE, StickyItems.BLAZE_MODULE, StickyItems.CHORUS_MODULE,
        StickyItems.COMPASS_MODULE, StickyItems.BUZZER,
        // wax, and what is made of it
        StickyFluids.MOLTEN_WAX_BUCKET, StickyItems.BLANK_WAX_CYLINDER, StickyItems.WAX_RECORDER,
        StickyItems.CYLINDER_PLAYER, StickyItems.GREASE_SYRINGE);

    /** Ooze and slime: cloning, then storing rotation in slime and carrying it through Slimelines. */
    public static final List<ItemLike> OOZE = List.of(
        StickyItems.CLONING_CHAMBER, StickyItems.OOZE_SYRINGE, StickyFluids.MYSTERIOUS_OOZE_BUCKET,
        StickyItems.SLIME_ACCUMULATOR, StickyItems.SQUEEZER, StickyItems.OOZE_ENGINE, StickyItems.SLIMELINE_PYLON,
        StickyItems.SLIMELINE);

    private StickyCreativeTab() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_sticky"))
            .icon(() -> new ItemStack(StickyItems.DRONEPORT))
            .displayItems((parameters, output) -> {
                HONEY.forEach(output::accept);
                OOZE.forEach(output::accept);
            })
            .build());
    }
}
