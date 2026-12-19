package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/** The End biomes and what each is made of. Their data is in {@code worldgen/biome}. */
public enum EndLand {
    /** Walls, pillars and wells that fall up. */
    RUINS("the_ruins", EndBlocks.FALLSTONE),
    /** Spikes of stone that drips up. */
    SPIRES("the_spires", EndBlocks.SPIRESTONE),
    /** Stone in columns, like stairs, some of them afloat. */
    STEPS("the_steps", EndBlocks.STEPSTONE);

    public final ResourceKey<Biome> biome;
    public final EndBlocks.Set blocks;

    EndLand(String name, EndBlocks.Set blocks) {
        this.biome = ResourceKey.create(Registries.BIOME, CreateElsewhere.asResource(name));
        this.blocks = blocks;
    }

    public static @Nullable EndLand of(Holder<Biome> biome) {
        for (EndLand land : values())
            if (biome.is(land.biome))
                return land;
        return null;
    }
}
