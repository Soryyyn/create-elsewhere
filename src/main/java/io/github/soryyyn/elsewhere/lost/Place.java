package io.github.soryyyn.elsewhere.lost;

import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import org.jspecify.annotations.Nullable;

/** Where the inside of a bubble is: a biome, and with it the dimension that biome is at home in. */
public record Place(Holder<Biome> biome) {
    /** The lightmap is one for the whole screen, so these would change the light outside the bubble too. */
    private static final Set<EnvironmentAttribute<?>> LIGHT = Set.of(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, EnvironmentAttributes.SKY_LIGHT_COLOR,
        EnvironmentAttributes.SKY_LIGHT_FACTOR, EnvironmentAttributes.BLOCK_LIGHT_TINT);

    public static @Nullable Place of(Level level, String biome) {
        Identifier id = biome.isEmpty() ? null : Identifier.tryParse(biome);
        return id == null ? null : level.registryAccess().lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, id)).map(Place::new).orElse(null);
    }

    public static @Nullable Place at(Level level, double x, double y, double z) {
        for (Domes.Dome dome : Domes.in(level))
            if (dome.place() != null && dome.holds(x, y, z))
                return dome.place();
        return null;
    }

    private ResourceKey<DimensionType> home() {
        return biome.is(BiomeTags.IS_NETHER) ? BuiltinDimensionTypes.NETHER : biome.is(BiomeTags.IS_END) ? BuiltinDimensionTypes.END : BuiltinDimensionTypes.OVERWORLD;
    }

    /** A biome of the same dimension needs no more than its name: the game asks the biome itself for the rest. */
    private boolean foreign(Level level) {
        return !level.dimensionTypeRegistration().is(home());
    }

    private <V> V value(Level level, EnvironmentAttribute<V> attribute) {
        DimensionType home = level.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(home()).value();
        return biome.value().getAttributes().applyModifier(attribute, home.attributes().applyModifier(attribute, attribute.defaultValue()));
    }

    public static void addTo(EnvironmentAttributeSystem.Builder builder, Level level) {
        for (EnvironmentAttribute<?> attribute : BuiltInRegistries.ENVIRONMENT_ATTRIBUTE)
            if (attribute.isPositional() && !LIGHT.contains(attribute))
                addTo(builder, level, attribute);
    }

    private static <V> void addTo(EnvironmentAttributeSystem.Builder builder, Level level, EnvironmentAttribute<V> attribute) {
        builder.addPositionalLayer(attribute, (outside, pos, weights) -> {
            Place place = at(level, pos.x, pos.y, pos.z);
            return place == null || !place.foreign(level) ? outside : place.value(level, attribute);
        });
    }
}
