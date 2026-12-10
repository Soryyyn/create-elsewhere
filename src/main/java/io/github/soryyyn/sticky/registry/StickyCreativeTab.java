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
                output.accept(StickyItems.MECHANICAL_BEE);
                output.accept(StickyItems.BLAZE_FRAME);
                output.accept(StickyItems.CHORUS_FRAME);
                output.accept(StickyItems.COMPASS_FRAME);
                output.accept(StickyItems.BUZZER);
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
                output.accept(StickyItems.WAX_GREASE);
                output.accept(StickyItems.GREASE_TUBE);
                output.accept(StickyItems.COMB_HIVE);
                output.accept(StickyItems.EMPTY_COMB);
                output.accept(StickyItems.CAPPED_COMB);
                output.accept(StickyItems.UNCAPPED_COMB);
                output.accept(StickyItems.WAX_CAPPINGS);
                output.accept(StickyItems.EMPTY_MAGMA_BURNER);
                output.accept(StickyItems.MAGMA_BURNER);
                output.accept(StickyFluids.LIQUID_MAGMA_BUCKET);
                output.accept(StickyItems.BRULEE_BASE);
                output.accept(StickyItems.MAGMA_BRULEE);
                output.accept(StickyItems.HEAT_PIPE);
                output.accept(StickyItems.OOZE_WELL);
                output.accept(StickyItems.DOWSING_ROD);
                output.accept(StickyFluids.LIQUID_SLIME_BUCKET);
                output.accept(StickyItems.BENDY_SHAFT);
                output.accept(StickyItems.DETONATION_HOOD);
                output.accept(StickyItems.TUNNEL_CHARGE);
                output.accept(StickyItems.LAYER_CHARGE);
                output.accept(StickyItems.DIAMOND_DUST);
                // and what the mod works with: what bees make
                output.accept(Items.HONEY_BOTTLE);
                output.accept(AllItems.HONEY_BUCKET);
                output.accept(Items.HONEY_BLOCK);
                output.accept(Items.HONEYCOMB_BLOCK);
            })
            .build());
    }
}
