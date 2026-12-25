package io.github.soryyyn.elsewhere.depths;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.weather.Comet;
import io.github.soryyyn.elsewhere.depths.world.DepthsFeature;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.biome.v1.TheEndBiomes;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;

/** The void under the End. {@code dimension_type/the_end.json} makes room for it. */
public final class Depths {
    private Depths() {
    }

    /** Where a dimension ended before the void was opened. What reached to the bottom of the End still stops there. */
    public static int oldBottom(LevelReader level) {
        return level instanceof Level real && real.dimension() == Level.END ? Depth.SHALLOWS.top : level.getMinY();
    }

    /**
     * The void kills from as high up as ever, but not what only falls through it or is in a Void Dome's bubble, nor who has
     * Void Resistance or can fly and take no harm. What was dropped falls all the way down before it is gone, and so does a package. Contraptions are left to the pressure
     * ({@link io.github.soryyyn.elsewhere.depths.pressure.Strain}).
     */
    public static int deadlyBottom(Entity entity) {
        boolean safe = entity instanceof Comet || entity instanceof FallingBlockEntity || entity instanceof ItemEntity
            || entity instanceof PackageEntity || entity instanceof AbstractContraptionEntity || entity instanceof Player player && (player.isCreative() || player.isSpectator())
            || sheltered(entity) || entity instanceof LivingEntity living && living.hasEffect(VoidResistance.EFFECT);
        return safe ? entity.level().getMinY() : oldBottom(entity.level());
    }

    /** Whether it is in a Void Dome's bubble. A player in one where the void would kill has found an air pocket. */
    private static boolean sheltered(Entity entity) {
        boolean sheltered = Domes.shelters(entity);
        if (sheltered && entity instanceof ServerPlayer player && player.level().dimension() == Level.END
            && player.getY() < oldBottom(player.level()) - 64)
            ElsewhereTriggers.IN_BUBBLE.trigger(player);
        return sheltered;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE, CreateElsewhere.asResource("depths"), DepthsFeature.CODEC);
        // these are the midlands of highlands that don't exist: it only makes them known to the End (#under puts them there)
        for (Depth depth : Depth.values())
            TheEndBiomes.addMidlandsBiome(depth.biome, depth.biome, 1);
    }

    /** The same biomes, with the void's below y 0. */
    public static BiomeResolver under(BiomeResolver resolver, Set<Holder<Biome>> possible) {
        Map<Depth, Holder<Biome>> biomes = new EnumMap<>(Depth.class);
        for (Holder<Biome> biome : possible)
            for (Depth depth : Depth.values())
                if (biome.is(depth.biome))
                    biomes.put(depth, biome);
        if (biomes.size() < Depth.values().length)
            return resolver;
        return (x, y, z) -> y < 0 ? biomes.get(Depth.at(QuartPos.toBlock(y))) : resolver.getNoiseBiome(x, y, z);
    }
}
