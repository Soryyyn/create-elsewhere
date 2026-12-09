package io.github.soryyyn.sticky.ooze;

import io.github.soryyyn.sticky.honey.StickyFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * What is under a spot, for the Ooze Well and the Dowsing Rod: slime in a slime chunk (the overworld chunks where
 * slimes spawn), magma in the basalt deltas (where magma cubes spawn), else nothing.
 */
public enum OozeSource {
    NONE, SLIME, MAGMA;

    /** The salt Minecraft seeds slime chunks with. */
    private static final long SLIME_SALT = 987234911L;

    /** The fluid an Ooze Well pumps here; null for nothing. */
    public @Nullable Fluid fluid() {
        return switch (this) {
            case SLIME -> StickyFluids.LIQUID_SLIME;
            case MAGMA -> StickyFluids.LIQUID_MAGMA;
            case NONE -> null;
        };
    }

    /** What is under {@code pos}; on a client, which can't tell slime chunks, never slime. */
    public static OozeSource at(Level level, BlockPos pos) {
        if (level.getBiome(pos).is(Biomes.BASALT_DELTAS))
            return MAGMA;
        if (level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD
            && isSlimeChunk(server, ChunkPos.containing(pos)))
            return SLIME;
        return NONE;
    }

    /** Whether slimes spawn in {@code chunk}, as Minecraft works it out from the world seed. */
    public static boolean isSlimeChunk(ServerLevel level, ChunkPos chunk) {
        return WorldgenRandom.seedSlimeChunk(chunk.x(), chunk.z(), level.getSeed(), SLIME_SALT).nextInt(10) == 0;
    }
}
