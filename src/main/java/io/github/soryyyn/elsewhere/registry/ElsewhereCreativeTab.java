package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import io.github.soryyyn.elsewhere.CreateElsewhere;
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
public final class ElsewhereCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateElsewhere.asResource("create_elsewhere"));

    /** Honey and wax, in the order you use them. */
    public static final List<ItemLike> HONEY = List.of(
        // the Droneport and what goes in it
        ElsewhereItems.DRONEPORT, ElsewhereItems.WAX_DRONE, ElsewhereItems.BLAZE_MODULE, ElsewhereItems.CHORUS_MODULE,
        ElsewhereItems.COMPASS_MODULE, ElsewhereItems.BUZZER,
        // the wax drones burn
        ElsewhereFluids.MOLTEN_WAX_BUCKET);

    /** Ooze and slime: cloning, then Gel Cubes. */
    public static final List<ItemLike> OOZE = List.of(
        ElsewhereItems.CLONING_CHAMBER, ElsewhereItems.OOZE_SYRINGE, ElsewhereFluids.MYSTERIOUS_OOZE_BUCKET,
        ElsewhereItems.SLIME_SHEET, ElsewhereItems.EMPTY_GEL_CUBE);

    private ElsewhereCreativeTab() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_elsewhere"))
            .icon(() -> new ItemStack(ElsewhereItems.DRONEPORT))
            .displayItems((parameters, output) -> {
                HONEY.forEach(output::accept);
                OOZE.forEach(output::accept);
                // full cubes of a few fluids, for creative players
                for (net.minecraft.world.level.material.Fluid fluid : List.of(
                    net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.LAVA,
                    ElsewhereFluids.MOLTEN_WAX, ElsewhereFluids.MYSTERIOUS_OOZE))
                    output.accept(io.github.soryyyn.elsewhere.gel.GelCubes.filled(
                        io.github.soryyyn.elsewhere.gel.GelContents.of(new com.zurrtum.create.infrastructure.fluids.FluidStack(
                            fluid, io.github.soryyyn.elsewhere.gel.GelContents.BUCKET),
                            io.github.soryyyn.elsewhere.gel.GelContents.MAX_BUCKETS)));
            })
            .build());
    }
}
