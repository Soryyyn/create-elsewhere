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
        new Section("vacuum", Stream.of(PressureBlocks.ITEMS, PressureMachines.ITEMS, MachineParts.OF_VACUUM).<ItemLike>flatMap(List::stream)
            .filter(item -> Stream.<ItemLike>of(PressureMachines.VOIDPORT, PressureMachines.UNSTABLE_STATION).noneMatch(other -> other.asItem() == item.asItem()))
            .toList()),
        new Section("matter", List.of(ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER, ElsewhereItems.CLONING_CHAMBER, ElsewhereItems.SAMPLING_SYRINGE,
            PressureMachines.VOIDPORT, PressureMachines.UNSTABLE_STATION, ElsewhereItems.END_STONE_DUST, ElsewhereItems.STABILIZED_MATTER, MachineParts.MATTER_CELL)));

    /** Items under one banner, whose texture and title go by the name. */
    public record Section(String name, List<ItemLike> items) {
        public List<ItemStack> stacks() {
            return items.stream().map(ItemStack::new).toList();
        }

        public int size() {
            return items.size();
        }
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
    public static List<ItemStack> shown() {
        return SECTIONS.stream().flatMap(section -> section.stacks().stream()).toList();
    }
}
