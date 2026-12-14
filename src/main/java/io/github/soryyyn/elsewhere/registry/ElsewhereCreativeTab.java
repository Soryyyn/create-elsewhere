package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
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

/**
 * The mod's creative tab, in three sections, each under a banner of its own (CreativeBanner): drones, Gloam, then the
 * End's blocks.
 */
public final class ElsewhereCreativeTab {
    public static final ResourceKey<CreativeModeTab> MAIN =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, CreateElsewhere.asResource("create_elsewhere"));

    /** The drones, in the order you use them. */
    public static final List<ItemLike> DRONES = List.of(
        // the Droneport and what goes in it
        ElsewhereItems.DRONEPORT, ElsewhereItems.GLOAM_DRONE, ElsewhereItems.BUZZER,
        // the Gloam the drones burn
        ElsewhereFluids.GLOAM_BUCKET);

    /** Gloam and slime: cloning, then Gel Cubes. */
    public static final List<ItemLike> GLOAM = List.of(
        ElsewhereItems.CLONING_CHAMBER, ElsewhereItems.GLOAM_SYRINGE,
        ElsewhereItems.SLIME_SHEET, ElsewhereItems.EMPTY_GEL_CUBE);

    /** The End's blocks: its ground, its trees' wood (in vanilla's order), then the Vestige ruin stone. */
    public static final List<ItemLike> ELSEWHERE = List.of(
        ElsewhereItems.UMBRA_GRASS,
        ElsewhereItems.UMBRA_LOG, ElsewhereItems.UMBRA_WOOD, ElsewhereItems.STRIPPED_UMBRA_LOG,
        ElsewhereItems.STRIPPED_UMBRA_WOOD, ElsewhereItems.UMBRA_PLANKS, ElsewhereItems.UMBRA_STAIRS,
        ElsewhereItems.UMBRA_SLAB, ElsewhereItems.UMBRA_FENCE, ElsewhereItems.UMBRA_FENCE_GATE,
        ElsewhereItems.UMBRA_DOOR, ElsewhereItems.UMBRA_TRAPDOOR, ElsewhereItems.UMBRA_PRESSURE_PLATE,
        ElsewhereItems.UMBRA_BUTTON, ElsewhereItems.UMBRA_SIGN, ElsewhereItems.UMBRA_HANGING_SIGN,
        ElsewhereItems.UMBRA_SHELF, ElsewhereItems.UMBRA_LEAVES, ElsewhereItems.UMBRA_SAPLING,
        ElsewhereItems.VESTIGE_BLOCK, ElsewhereItems.VESTIGE_STAIRS, ElsewhereItems.VESTIGE_SLAB,
        ElsewhereItems.VESTIGE_PILLAR, ElsewhereItems.VESTIGE_BRICKS, ElsewhereItems.VESTIGE_BRICK_STAIRS,
        ElsewhereItems.VESTIGE_BRICK_SLAB, ElsewhereItems.VESTIGE_BRICK_WALL, ElsewhereItems.CRACKED_VESTIGE_BRICKS,
        ElsewhereItems.CARVED_VESTIGE);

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
                ELSEWHERE.forEach(output::accept);
            })
            .build());
    }
}
