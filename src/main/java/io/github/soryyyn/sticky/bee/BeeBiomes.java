package io.github.soryyyn.sticky.bee;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.registry.StickyAttachments;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.biome.Biome;

/**
 * Plain bees take the look of the biome they live in, like vanilla's warm and cold farm animals. Bee nests only grow in
 * a few biomes, so a bee changes its look where it pollinates: a plain bee that gathers nectar from a flower in a
 * desert becomes a warm bee, in a cherry grove a cherry bee, in plains a common bee again. The first time a bee
 * without a variant comes into the world (out of a nest, from a spawn egg, an old bee from before) it takes the look of
 * where it is. A bee's babies take one parent's look. Nether, End and Sculk bees keep theirs.
 *
 * <p>The biome's look is the variant of the first {@code create_sticky:spawns_<variant>_bees} biome tag that has it,
 * else common.
 */
public final class BeeBiomes {
    private static final List<Spawn> SPAWNS = List.of(
        new Spawn(tag("spawns_lush_bees"), BeeVariant.LUSH),
        new Spawn(tag("spawns_cherry_bees"), BeeVariant.CHERRY),
        new Spawn(tag("spawns_swamp_bees"), BeeVariant.SWAMP),
        new Spawn(tag("spawns_cold_bees"), BeeVariant.COLD),
        new Spawn(tag("spawns_warm_bees"), BeeVariant.WARM));

    private BeeBiomes() {
    }

    private record Spawn(TagKey<Biome> biomes, BeeVariant variant) {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.getType() == EntityTypes.BEE && entity instanceof Bee bee
                && !bee.hasAttached(StickyAttachments.BEE_VARIANT))
                Bees.setVariant(bee, of(level, bee.blockPosition()));
        });
    }

    /** A plain bee that just gathered nectar takes the look of where its flower is. */
    public static void pollinated(Bee bee) {
        if (!(bee.level() instanceof ServerLevel level) || Bees.variant(bee).kind() != BeeVariant.Kind.COMMON
            || Bees.variant(bee) == BeeVariant.SCULK || !bee.hasSavedFlowerPos())
            return;
        BeeVariant variant = of(level, bee.getSavedFlowerPos());
        if (variant == Bees.variant(bee))
            return;
        Bees.setVariant(bee, variant);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, bee.getX(), bee.getY() + 0.3, bee.getZ(), 6, 0.25, 0.2, 0.25,
            0);
    }

    /** The look of a plain bee living at {@code pos}. */
    public static BeeVariant of(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        for (Spawn spawn : SPAWNS)
            if (biome.is(spawn.biomes()))
                return spawn.variant();
        return BeeVariant.COMMON;
    }

    private static TagKey<Biome> tag(String name) {
        return TagKey.create(Registries.BIOME, CreateSticky.asResource(name));
    }
}
