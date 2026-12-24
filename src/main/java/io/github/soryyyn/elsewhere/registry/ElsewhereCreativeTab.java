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

/** The mod's creative tab, in sections, each under a banner of its own (CreativeBanner). */
public final class ElsewhereCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateElsewhere.asResource("create_elsewhere"));

    /** The sections from top to bottom. */
    public static final List<Section> SECTIONS = List.of(
        new Section("vacuum", Stream.of(List.of(DepthsBlocks.HULL_CASING), PressureBlocks.ITEMS, PressureMachines.ITEMS).<ItemLike>flatMap(List::stream)
            .filter(item -> item.asItem() != PressureMachines.VOID_DOME.asItem()).toList()),
        new Section("matter", List.of(ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER, ElsewhereItems.CLONING_CHAMBER,
            ElsewhereItems.SAMPLING_SYRINGE, ElsewhereItems.STABILIZED_MATTER)),
        new Section("below_void", Stream.of(DepthsBlocks.ITEMS, DepthsItems.ITEMS, List.of(PressureMachines.VOID_DOME, ElsewhereItems.ABYSSAL_GLUE))
            .<ItemLike>flatMap(List::stream).filter(item -> item.asItem() != DepthsBlocks.HULL_CASING.asItem()).toList()));

    /** Items under one banner, whose texture and title go by the name. */
    public record Section(String name, List<ItemLike> items) {
    }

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
        return SECTIONS.stream().flatMap(section -> section.items().stream()).toList();
    }
}
