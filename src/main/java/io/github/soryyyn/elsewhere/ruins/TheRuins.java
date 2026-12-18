package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ruins.world.FlickerGroundFeature;
import io.github.soryyyn.elsewhere.ruins.world.FlickerGrowthFeature;
import io.github.soryyyn.elsewhere.ruins.world.IsletFeature;
import io.github.soryyyn.elsewhere.ruins.world.RuinPiece;
import io.github.soryyyn.elsewhere.ruins.world.RuinStructure;
import io.github.soryyyn.elsewhere.ruins.world.SmallRuinFeature;
import net.fabricmc.fabric.api.biome.v1.TheEndBiomes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.AttributeRange;
import net.minecraft.world.attribute.AttributeTypes;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.level.biome.Biome;

/**
 * The Ruins, an End biome: a city that fell up, and still does. Its data is in {@code worldgen/biome/the_ruins.json}. It
 * takes the place of some of the outer islands' highlands with their midlands and barrens, never of the main island.
 */
public final class TheRuins {
    public static final ResourceKey<Biome> BIOME =
        ResourceKey.create(Registries.BIOME, CreateElsewhere.asResource("the_ruins"));
    /** How much of the Ruins' own sky there is. It fades in as the player comes into the biome. */
    public static final EnvironmentAttribute<Float> SKY = EnvironmentAttribute.builder(AttributeTypes.FLOAT)
        .defaultValue(0F).valueRange(AttributeRange.UNIT_FLOAT).spatiallyInterpolated().syncable().build();

    /** Against vanilla's End highlands, which weigh 1. Fabric picks by a noise: 2 makes about a fifth of the islands. */
    private static final double WEIGHT = 2;

    private TheRuins() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENVIRONMENT_ATTRIBUTE, CreateElsewhere.asResource("visual/ruins_sky"), SKY);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("flicker_ground"),
            FlickerGroundFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("flicker_growth"),
            FlickerGrowthFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("islet"), IsletFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("small_ruin"), SmallRuinFeature.CODEC);
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, CreateElsewhere.asResource("ruin"), RuinStructure.TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, CreateElsewhere.asResource("ruin"), RuinPiece.TYPE);
        TheEndBiomes.addHighlandsBiome(BIOME, WEIGHT);
        TheEndBiomes.addMidlandsBiome(BIOME, BIOME, 1);
        TheEndBiomes.addBarrensBiome(BIOME, BIOME, 1);
    }
}
