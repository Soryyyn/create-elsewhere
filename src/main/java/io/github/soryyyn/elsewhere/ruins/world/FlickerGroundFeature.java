package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import io.github.soryyyn.elsewhere.ruins.Accent;
import io.github.soryyyn.elsewhere.ruins.RuinsNoise;
import io.github.soryyyn.elsewhere.ruins.TheRuins;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * The ground of a chunk: Flickerturf on the End stone, with bare Fallstone in patches, and Fallstone that gets rarer
 * further down. Only the columns in the biome, so that its border runs through a chunk.
 */
public class FlickerGroundFeature implements Feature {
    public static final MapCodec<FlickerGroundFeature> CODEC = MapCodec.unit(FlickerGroundFeature::new);
    private static final int DEEP = 5;

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        RuinLines lines = new RuinLines(level, ChunkPos.containing(origin));
        BlockState stone = RuinsBlocks.FALLSTONE.defaultBlockState();
        for (int x = origin.getX() & ~15, endX = x + 16; x < endX; x++)
            for (int z = origin.getZ() & ~15, endZ = z + 16; z < endZ; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (top <= level.getMinY() || !level.getBiome(pos.set(x, top, z)).is(TheRuins.BIOME))
                    continue;
                Accent line = lines.at(x, z);
                BlockState turf = line == null ? RuinsBlocks.FLICKERTURF.defaultBlockState() : RuinsBlocks.FLICKERTURF.leadingTo(line);
                boolean bare = line == null && RuinsNoise.smooth(x / 9.0, z / 9.0, 30) + random.nextDouble() * 0.16 > 0.83;
                int below = DEEP + 1;
                for (int y = top; y > level.getMinY(); y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    // a ruin of the chunk next door can already stand here
                    if (!state.is(Blocks.END_STONE)) {
                        below = state.isSolidRender() ? below + 1 : 0;
                        continue;
                    }
                    if (below == 0 && !bare)
                        level.setBlock(pos, turf, Block.UPDATE_CLIENTS);
                    else if (below <= DEEP && random.nextInt(DEEP + 1) >= below)
                        level.setBlock(pos, stone, Block.UPDATE_CLIENTS);
                    below++;
                }
            }
        return true;
    }
}
