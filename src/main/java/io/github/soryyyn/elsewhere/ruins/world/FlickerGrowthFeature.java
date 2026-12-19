package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import io.github.soryyyn.elsewhere.ruins.FlickerturfBlock;
import io.github.soryyyn.elsewhere.ruins.RuinsNoise;
import io.github.soryyyn.elsewhere.ruins.TheRuins;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** What grows in a chunk: thick meadows of Flickergrass, patches of Risevine, and some of both on the ruins. */
public class FlickerGrowthFeature implements Feature {
    public static final MapCodec<FlickerGrowthFeature> CODEC = MapCodec.unit(FlickerGrowthFeature::new);
    /** The lowest ground of an End island that anything grows on. */
    private static final int LOWEST = 30;
    private static final int LONGEST_VINE = 12;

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
                if (top < LOWEST || !level.getBiome(pos.set(x, top, z)).is(TheRuins.BIOME))
                    continue;
                boolean open = true;
                for (int y = top; y >= LOWEST; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (open && !state.isAir() && state.isSolidRender())
                        grow(level, random, pos.immutable().above());
                    open = state.isAir();
                }
            }
        return true;
    }

    /** Something or nothing, as the place has it. */
    static void grow(WorldGenLevel level, RandomSource random, BlockPos pos) {
        BlockState ground = level.getBlockState(pos.below());
        boolean turf = ground.is(RuinsBlocks.FLICKERTURF);
        if (!turf && !ground.is(RuinsBlocks.FLICKER_GROWS_ON) || !level.isEmptyBlock(pos)
            || turf && ground.getValue(FlickerturfBlock.LINE) != FlickerturfBlock.Line.NONE)
            return;
        double meadow = RuinsNoise.smooth(pos.getX() / 17.0, pos.getZ() / 17.0, 40);
        double vines = RuinsNoise.smooth(pos.getX() / 6.0, pos.getZ() / 6.0, 41);
        double roll = random.nextDouble();
        if (vines > 0.8 && roll < (turf ? 0.3 : 0.2) || !turf && roll < 0.015)
            vine(level, random, pos, 1 + random.nextInt(vines > 0.88 ? LONGEST_VINE : 5));
        else if (random.nextDouble() < (turf ? 0.1 + 0.75 * meadow * meadow : 0.1)) {
            if (turf && meadow > 0.55 && random.nextInt(4) == 0 && level.isEmptyBlock(pos.above()))
                DoublePlantBlock.placeAt(level, RuinsBlocks.TALL_FLICKERGRASS.defaultBlockState(), pos, Block.UPDATE_CLIENTS);
            else
                level.setBlock(pos, RuinsBlocks.FLICKERGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void vine(WorldGenLevel level, RandomSource random, BlockPos pos, int high) {
        for (int up = 0; up < high; up++) {
            boolean last = up == high - 1 || !level.isEmptyBlock(pos.above());
            level.setBlock(pos, last ? RuinsBlocks.RISEVINE.getStateForPlacement(random)
                : RuinsBlocks.RISEVINE_PLANT.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (last)
                return;
            pos = pos.above();
        }
    }
}
