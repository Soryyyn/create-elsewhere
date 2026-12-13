package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.CreateSticky;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Two tabs, one per half of the mod: honey and wax, ooze and slime. */
public final class StickyCreativeTab {
    public static final ResourceKey<CreativeModeTab> HONEY = key("honey");
    public static final ResourceKey<CreativeModeTab> OOZE = key("ooze");

    private StickyCreativeTab() {
    }

    public static void register() {
        register(HONEY, () -> new ItemStack(StickyItems.DRONEPORT), (parameters, output) -> {
            // the Droneport and what goes in it
            output.accept(StickyItems.DRONEPORT);
            output.accept(StickyItems.WAX_DRONE);
            output.accept(StickyItems.BLAZE_MODULE);
            output.accept(StickyItems.CHORUS_MODULE);
            output.accept(StickyItems.COMPASS_MODULE);
            output.accept(StickyItems.BUZZER);
            // honey harvest, comb by comb down to the wax caps
            output.accept(StickyItems.COMB_HIVE);
            output.accept(StickyItems.EMPTY_COMB);
            output.accept(StickyItems.CAPPED_COMB);
            output.accept(StickyItems.UNCAPPED_COMB);
            output.accept(StickyItems.WAX_CAPPINGS);
            // wax, and what is made of it
            output.accept(StickyFluids.MOLTEN_WAX_BUCKET);
            output.accept(StickyItems.BLANK_WAX_CYLINDER);
            output.accept(StickyItems.WAX_RECORDER);
            output.accept(StickyItems.CYLINDER_PLAYER);
            output.accept(StickyItems.GREASE_SYRINGE);
        });
        register(OOZE, () -> new ItemStack(StickyItems.CLONING_CHAMBER), (parameters, output) -> {
            // cloning
            output.accept(StickyItems.CLONING_CHAMBER);
            output.accept(StickyItems.OOZE_SYRINGE);
            output.accept(StickyFluids.MYSTERIOUS_OOZE_BUCKET);
        });
    }

    private static ResourceKey<CreativeModeTab> key(String name) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateSticky.asResource(name));
    }

    private static void register(ResourceKey<CreativeModeTab> key, Supplier<ItemStack> icon,
        CreativeModeTab.DisplayItemsGenerator items) {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, key, FabricCreativeModeTab.builder()
            .title(Component.translatable(key.identifier().toLanguageKey("itemGroup")))
            .icon(icon)
            .displayItems(items)
            .build());
    }
}
