package io.github.soryyyn.elsewhere.end;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * The Umbra Grove's ground: the top End stone of every column of the chunk that is in the grove turns to Umbra
 * Grass. Vanilla's End has no surface rules for its biomes, so this does it, once a chunk, like vanilla's
 * freeze_top_layer. After the Gloam pools (their rims get grass), before the ruins and trees; leaves of trees from
 * chunks next to it don't keep the grass off.
 */
public record UmbraGrassSurfaceFeature() implements Feature {
    public static final MapCodec<UmbraGrassSurfaceFeature> CODEC = MapCodec.unit(UmbraGrassSurfaceFeature::new);

    @Override
    public MapCodec<UmbraGrassSurfaceFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        BlockPos.MutableBlockPos top = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                top.set(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
                if (top.getY() < level.getMinY() || !level.getBlockState(top).is(Blocks.END_STONE)
                    || !level.getBiome(top).is(UmbraGrove.BIOME))
                    continue;
                level.setBlock(top, ElsewhereBlocks.UMBRA_GRASS.defaultBlockState(), 2);
                placed = true;
            }
        }
        return placed;
    }
}
