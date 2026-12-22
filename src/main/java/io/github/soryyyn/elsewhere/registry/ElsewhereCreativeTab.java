package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** The mod's creative tab, its items under a banner (CreativeBanner). */
public final class ElsewhereCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateElsewhere.asResource("create_elsewhere"));

    public static final List<ItemLike> UNSTABLE_MATTER = List.of(
        ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER,
        ElsewhereItems.CLONING_CHAMBER,
        ElsewhereItems.SAMPLING_SYRINGE, ElsewhereItems.STABILIZED_MATTER, ElsewhereItems.BLOCK_OF_UNSTABLE_MATTER, ElsewhereItems.ABYSSAL_GLUE);

    private ElsewhereCreativeTab() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_elsewhere"))
            .icon(() -> new ItemStack(ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER))
            .displayItems((parameters, output) -> shown().forEach(output::accept))
            .build());
    }

    /** Everything the tab shows, in order. */
    public static List<ItemLike> shown() {
        return Stream.of(UNSTABLE_MATTER, LostMachines.ITEMS, DepthsBlocks.ITEMS, DepthsItems.ITEMS, PressureBlocks.ITEMS, PressureMachines.ITEMS)
            .<ItemLike>flatMap(List::stream).toList();
    }
}
