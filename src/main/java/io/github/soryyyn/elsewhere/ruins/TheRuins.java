package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ruins.world.FallenWellPiece;
import io.github.soryyyn.elsewhere.ruins.world.FallenWellStructure;
import io.github.soryyyn.elsewhere.ruins.world.SmallRuinFeature;
import net.fabricmc.fabric.api.biome.v1.TheEndBiomes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * The Ruins, an End biome where old ruins fall up. Its data is in {@code worldgen/biome/the_ruins.json}. It takes
 * the place of some of the outer islands' highlands with their midlands and barrens, never of the main island.
 */
public final class TheRuins {
    public static final ResourceKey<Biome> BIOME =
        ResourceKey.create(Registries.BIOME, CreateElsewhere.asResource("the_ruins"));

    /** Against vanilla's End highlands, which weigh 1. Fabric picks by a noise: 2 makes about a fifth of the islands. */
    private static final double WEIGHT = 2;

    private TheRuins() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("small_ruin"), SmallRuinFeature.CODEC);
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, CreateElsewhere.asResource("fallen_well"), FallenWellStructure.TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, CreateElsewhere.asResource("fallen_well"), FallenWellPiece.TYPE);
        TheEndBiomes.addHighlandsBiome(BIOME, WEIGHT);
        TheEndBiomes.addMidlandsBiome(BIOME, BIOME, 1);
        TheEndBiomes.addBarrensBiome(BIOME, BIOME, 1);
    }
}
