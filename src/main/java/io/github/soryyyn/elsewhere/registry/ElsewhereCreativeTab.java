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

/** The mod's creative tab, in two sections, each under a banner of its own (CreativeBanner): drones, then Gloam. */
public final class ElsewhereCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateElsewhere.asResource("create_elsewhere"));

    /** The drones, in the order you use them. */
    public static final List<ItemLike> DRONES = List.of(
        // the Droneport and what goes in it
        ElsewhereItems.DRONEPORT, ElsewhereItems.GLOAM_DRONE,
        // the Gloam the drones burn
        ElsewhereFluids.GLOAM_BUCKET);

    /** Gloam and slime: cloning, then Gel Cubes. */
    public static final List<ItemLike> GLOAM = List.of(
        // where Gloam comes from, then what uses it
        ElsewhereItems.ABYSSAL_PULLEY, ElsewhereItems.GLOAM_GULLET, ElsewhereItems.GLOAM_TETHER,
        ElsewhereItems.GLOAM_SIPHON, ElsewhereItems.CLONING_CHAMBER, ElsewhereItems.GLOAM_SYRINGE, ElsewhereItems.SLIME_SHEET, ElsewhereItems.EMPTY_GEL_CUBE);

    private ElsewhereCreativeTab() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_elsewhere"))
            .icon(() -> new ItemStack(ElsewhereItems.DRONEPORT))
            .displayItems((parameters, output) -> {
                DRONES.forEach(output::accept);
                GLOAM.forEach(output::accept);
                // full cubes of a few fluids, for creative players
                for (net.minecraft.world.level.material.Fluid fluid : List.of(
                    net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.LAVA,
                    ElsewhereFluids.GLOAM))
                    output.accept(io.github.soryyyn.elsewhere.gel.GelCubes.filled(
                        io.github.soryyyn.elsewhere.gel.GelContents.of(new com.zurrtum.create.infrastructure.fluids.FluidStack(
                            fluid, io.github.soryyyn.elsewhere.gel.GelContents.BUCKET),
                            io.github.soryyyn.elsewhere.gel.GelContents.MAX_BUCKETS)));
            })
            .build());
    }
}
