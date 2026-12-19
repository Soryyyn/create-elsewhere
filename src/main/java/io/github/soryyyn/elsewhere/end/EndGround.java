package io.github.soryyyn.elsewhere.end;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** The ground of the islands with an End biome of ours, without what stands on it and hangs over it. */
public final class EndGround {
    /** Lower than any island. */
    public static final int NONE_BELOW = 20;
    /** How far the ground may be from where the terrain has it, as what is built there takes some away. */
    private static final int OFF = 2;

    private EndGround() {
    }

    /**
     * The nearest block of ground with room to stand on it, so many blocks away at most; null if no such biome is as
     * near.
     */
    public static @Nullable BlockPos near(ServerLevel level, BlockPos around, int within) {
        if (!isLandWithin(level, around, within))
            return null;
        for (int far = 0; far <= within; far++)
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

    /** Looks a quart further than asked: the game blurs the borders of biomes by as much. */
    private static boolean isLandWithin(ServerLevel level, BlockPos around, int far) {
        int y = QuartPos.fromBlock(around.getY());
        for (int x = QuartPos.fromBlock(around.getX() - far) - 1; x <= QuartPos.fromBlock(around.getX() + far) + 1; x++)
            for (int z = QuartPos.fromBlock(around.getZ() - far) - 1; z <= QuartPos.fromBlock(around.getZ() + far) + 1; z++)
                if (EndLand.of(level.getNoiseBiome(x, y, z)) != null)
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
