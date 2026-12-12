package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.CreateSticky;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class StickyCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateSticky.asResource("create_sticky"));

    private StickyCreativeTab() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_sticky"))
            .icon(() -> new ItemStack(StickyItems.APIARY))
            .displayItems((parameters, output) -> {
                // the Apiary and what goes in it
                output.accept(StickyItems.APIARY);
                output.accept(StickyItems.MECHANICAL_BEE);
                output.accept(StickyItems.BLAZE_FRAME);
                output.accept(StickyItems.CHORUS_FRAME);
                output.accept(StickyItems.COMPASS_FRAME);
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
                // cloning
                output.accept(StickyItems.CLONING_CHAMBER);
                output.accept(StickyItems.OOZE_SYRINGE);
                output.accept(StickyFluids.MYSTERIOUS_OOZE_BUCKET);
            })
            .build());
    }
}
