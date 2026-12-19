package io.github.soryyyn.elsewhere.ruins;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** The ground of the Ruins' islands, without the ruins and islets that stand on it and hang over it. */
public final class RuinsGround {
    /** Lower than any island. */
    public static final int NONE_BELOW = 20;
    /** How far the ground may be from where the terrain has it, as ruins take some away. */
    private static final int OFF = 2;

    private RuinsGround() {
    }

    /**
     * The nearest block of ground with room to stand on it, from one distance to another; null if the Ruins aren't
     * as near.
     */
    public static @Nullable BlockPos near(ServerLevel level, BlockPos around, int from, int to) {
        if (!areRuinsWithin(level, around, to))
            return null;
        for (int far = from; far <= to; far++)
            for (int dx = -far; dx <= far; dx++)
                for (int dz = -far; dz <= far; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != far)
                        continue;
                    BlockPos ground = at(level, around.getX() + dx, around.getZ() + dz);
                    if (ground != null)
                        return ground;
                }
        return null;
    }

    private static boolean areRuinsWithin(ServerLevel level, BlockPos around, int far) {
        for (int dx = -far; dx <= far; dx += far)
            for (int dz = -far; dz <= far; dz += far)
                if (level.getBiome(around.offset(dx, 0, dz)).is(TheRuins.BIOME))
                    return true;
        return false;
    }

    private static @Nullable BlockPos at(ServerLevel level, int x, int z) {
        int terrain = height(level, x, z);
        if (terrain < NONE_BELOW)
            return null;
        for (int y = terrain + OFF; y >= terrain - OFF; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getBlockState(pos).isCollisionShapeFullBlock(level, pos) && isFree(level, pos.above())
                && isFree(level, pos.above(2)))
                return pos;
        }
        return null;
    }

    /** The top block of the terrain, as it was before anything was built on it. */
    public static int height(ServerLevel level, int x, int z) {
        ServerChunkCache chunks = level.getChunkSource();
        return chunks.getGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, chunks.randomState());
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
