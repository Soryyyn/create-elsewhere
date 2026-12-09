package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.CreateSticky;
import com.zurrtum.create.AllItems;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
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
                output.accept(StickyItems.APIARY);
                output.accept(StickyItems.HIVE_LINK);
                output.accept(StickyItems.POLLEN_DUSTER);
                output.accept(StickyItems.POLLEN);
                output.accept(StickyItems.HONEY_BLOB);
                output.accept(StickyFluids.MOLTEN_WAX_BUCKET);
                output.accept(StickyItems.BEESWAX_POLISH);
                output.accept(StickyItems.POLISH_TIN);
                output.accept(StickyItems.PATINA_SPRAY);
                output.accept(StickyItems.SPRAY_BOTTLE);
                output.accept(StickyItems.BLANK_WAX_CYLINDER);
                output.accept(StickyItems.WAX_RECORDER);
                output.accept(StickyItems.CYLINDER_PLAYER);
                output.accept(StickyItems.SLIME_REBOUNDER);
                output.accept(StickyItems.HONEY_GREASE);
                output.accept(StickyItems.GREASE_TUBE);
                output.accept(StickyFluids.ROYAL_JELLY_BUCKET);
                output.accept(StickyItems.ROYAL_JELLY_BLOCK);
                output.accept(StickyItems.BEE_CAGE);
                // and what the mod works with: bees, their homes and what they make
                output.accept(Items.BEE_SPAWN_EGG);
                StickyItems.BEE_SPAWN_EGGS.values().forEach(output::accept);
                output.accept(Items.BEE_NEST);
                output.accept(Items.BEEHIVE);
                output.accept(Items.HONEY_BOTTLE);
                output.accept(AllItems.HONEY_BUCKET);
                output.accept(Items.HONEY_BLOCK);
                output.accept(Items.HONEYCOMB_BLOCK);
            })
            .build());
        // the bee spawn eggs also next to vanilla's
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output ->
            output.insertAfter(Items.BEE_SPAWN_EGG, StickyItems.BEE_SPAWN_EGGS.values().toArray(new ItemLike[0])));
    }
}
