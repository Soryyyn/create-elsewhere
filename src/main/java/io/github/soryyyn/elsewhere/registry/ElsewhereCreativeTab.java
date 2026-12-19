package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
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

/** The mod's creative tab, its items under a banner (CreativeBanner). */
public final class ElsewhereCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateElsewhere.asResource("create_elsewhere"));

    public static final List<ItemLike> GLOAM = List.of(
        // where Gloam comes from, then what uses it
        ElsewhereItems.ABYSSAL_PULLEY, ElsewhereFluids.BUCKET_OF_GLOAM, ElsewhereItems.GLOAM_GULLET,
        ElsewhereItems.GLOAM_TETHER, ElsewhereItems.GLOAM_SIPHON, ElsewhereItems.CLONING_CHAMBER,
        ElsewhereItems.SAMPLING_SYRINGE, ElsewhereItems.UNMAKER, ElsewhereItems.COAGULATED_GLOAM, ElsewhereItems.BLOCK_OF_GLOAM);

    /** After the blocks of the End biomes. */
    public static final List<ItemLike> CAIRN = List.of(ElsewhereItems.CAIRNLIGHT, ElsewhereItems.CAIRN_SPAWN_EGG);

    private ElsewhereCreativeTab() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_elsewhere"))
            .icon(() -> new ItemStack(ElsewhereItems.GLOAM_GULLET))
            .displayItems((parameters, output) -> {
                GLOAM.forEach(output::accept);
                EndBlocks.ITEMS.forEach(output::accept);
                CAIRN.forEach(output::accept);
            })
            .build());
    }
}
