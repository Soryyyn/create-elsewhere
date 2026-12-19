package io.github.soryyyn.elsewhere.end.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.end.EndLand;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * The ground of an End biome: turf, some of its stone under it, then End stone. Only the columns in the biome, so that its
 * border runs through a chunk.
 */
public class TurfFeature implements Feature {
    public static final MapCodec<TurfFeature> CODEC = MapCodec.unit(TurfFeature::new);

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = origin.getX() & ~15, endX = x + 16; x < endX; x++)
            for (int z = origin.getZ() & ~15, endZ = z + 16; z < endZ; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                EndLand land = top <= level.getMinY() ? null : EndLand.of(level.getBiome(pos.set(x, top, z)));
                if (land == null)
                    continue;
                int deep = 2 + (int) (PlaceNoise.smooth(x / 7.0, z / 7.0, 31) * 3 + random.nextDouble());
                int below = deep + 1;
                for (int y = top; y > level.getMinY(); y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    // a ruin of the chunk next door can already stand here
                    if (!state.is(Blocks.END_STONE)) {
                        below = state.isSolidRender() ? below + 1 : 0;
                        continue;
                    }
                    if (below <= deep)
                        level.setBlock(pos, (below == 0 ? land.blocks.turf() : land.blocks.stone()).defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                    below++;
                }
            }
        return true;
    }
}
