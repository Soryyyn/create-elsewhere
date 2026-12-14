package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.biome.v1.TheEndBiomes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * The Umbra Grove, the End biome where Gloam is found: Umbra trees on Umbra Grass, Gloam pools in hollows between
 * them and Vestige ruin pieces. Its data is in {@code worldgen/biome/umbra_grove.json} (thick violet fog, Endermen
 * like the highlands) and the features it lists. It takes the place of some of the outer islands' highlands, with
 * their midlands and barrens, never of the main island.
 */
public final class UmbraGrove {
    public static final ResourceKey<Biome> BIOME =
        ResourceKey.create(Registries.BIOME, CreateElsewhere.asResource("umbra_grove"));
    /**
     * Against vanilla's End highlands, which weigh 1. Fabric picks by the size of a noise, not by share: a weight of 2
     * makes about a fifth of the outer islands grove (0.5 made one in 500 samples).
     */
    public static final double WEIGHT = 2.0;

    private UmbraGrove() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("gloam_pool"),
            GloamPoolFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("vestige_ruin"),
            VestigeRuinFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("umbra_grass_surface"),
            UmbraGrassSurfaceFeature.CODEC);
        TheEndBiomes.addHighlandsBiome(BIOME, WEIGHT);
        // the whole patch is grove: its midlands and barrens too, not vanilla's
        TheEndBiomes.addMidlandsBiome(BIOME, BIOME, 1.0);
        TheEndBiomes.addBarrensBiome(BIOME, BIOME, 1.0);
    }
}
