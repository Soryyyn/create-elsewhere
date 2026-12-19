package io.github.soryyyn.elsewhere.end;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.end.world.BlossomFeature;
import io.github.soryyyn.elsewhere.end.world.FallenWellPiece;
import io.github.soryyyn.elsewhere.end.world.FallenWellStructure;
import io.github.soryyyn.elsewhere.end.world.GrassFeature;
import io.github.soryyyn.elsewhere.end.world.PlaceNoise;
import io.github.soryyyn.elsewhere.end.world.SmallRuinFeature;
import io.github.soryyyn.elsewhere.end.world.SpireFeature;
import io.github.soryyyn.elsewhere.end.world.StepsFeature;
import io.github.soryyyn.elsewhere.end.world.TurfFeature;
import java.util.Arrays;
import java.util.Set;
import net.fabricmc.fabric.api.biome.v1.TheEndBiomes;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Puts the {@link EndLand}s into the End. They take the place of some of the outer islands' highlands with their midlands and
 * barrens, never of the main island.
 *
 * <p>Fabric lays biomes in rings round each other, so that an island would have stripes of all three. So it only knows the
 * Ruins, and {@link #inRegions} makes them another land in some regions.
 */
public final class EndBiomes {
    /** Against vanilla's End highlands, which weigh 1. */
    private static final double WEIGHT = 4;
    /** How wide a region with one land is, in blocks. */
    private static final int REGION = 640;

    private EndBiomes() {
    }

    public static void register() {
        feature("turf", TurfFeature.CODEC);
        feature("grass", GrassFeature.CODEC);
        feature("blossom", BlossomFeature.CODEC);
        feature("small_ruin", SmallRuinFeature.CODEC);
        feature("spire", SpireFeature.CODEC);
        feature("steps", StepsFeature.CODEC);
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, CreateElsewhere.asResource("fallen_well"), FallenWellStructure.TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, CreateElsewhere.asResource("fallen_well"), FallenWellPiece.TYPE);
        TheEndBiomes.addHighlandsBiome(EndLand.RUINS.biome, WEIGHT);
        for (EndLand land : EndLand.values()) {
            TheEndBiomes.addMidlandsBiome(land.biome, land.biome, 1);
            TheEndBiomes.addBarrensBiome(land.biome, land.biome, 1);
        }
    }

    private static void feature(String name, MapCodec<? extends Feature> codec) {
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource(name), codec);
    }

    /** The same biomes, with the land of the region in place of the Ruins. */
    public static BiomeResolver inRegions(BiomeResolver resolver, Climate.Sampler sampler, Set<Holder<Biome>> possible) {
        int seed = seed(sampler);
        return (x, y, z) -> {
            Holder<Biome> biome = resolver.getNoiseBiome(x, y, z);
            if (!biome.is(EndLand.RUINS.biome))
                return biome;
            EndLand land = landAt(QuartPos.toBlock(x), QuartPos.toBlock(z), seed);
            for (Holder<Biome> other : possible)
                if (other.is(land.biome))
                    return other;
            return biome;
        };
    }

    /** A sampler doesn't know the seed of its world, but the islands differ in each. */
    private static int seed(Climate.Sampler sampler) {
        double[] islands = new double[4];
        for (int i = 0; i < islands.length; i++)
            islands[i] = sampler.erosion().sampleValue(4096 * (i + 1), 0, 4096);
        return Arrays.hashCode(islands);
    }

    private static EndLand landAt(int x, int z, int seed) {
        EndLand[] lands = EndLand.values();
        return lands[(int) (PlaceNoise.nearest((double) x / REGION, (double) z / REGION, seed) * lands.length)];
    }
}
