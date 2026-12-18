package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import io.github.soryyyn.elsewhere.ruins.RuinsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * A piece of ground that came loose and hangs in the sky, pointed at the bottom, rubble below it. It brings its own turf
 * and growth: it can reach into a chunk that already has them.
 */
public class IsletFeature implements Feature {
    public static final MapCodec<IsletFeature> CODEC = MapCodec.unit(IsletFeature::new);

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (RuinStructure.isNear(level, origin, 8))
            return false;
        int ground = Math.max(50, level.getHeight(Heightmap.Types.WORLD_SURFACE, origin));
        double radius = 2 + random.nextDouble() * random.nextDouble() * 5.5;
        int high = (int) (radius * (1.3 + random.nextDouble() * 0.7)), seed = random.nextInt();
        BlockPos top = origin.atY(ground + high + 8 + random.nextInt(24));
        for (int down = 0; down <= high; down++) {
            double at = radius * Math.sqrt(1 - (double) down / (high + 1));
            for (int x = -8; x <= 8; x++)
                for (int z = -8; z <= 8; z++)
                    if (Math.hypot(x, z) + RuinsNoise.hash(x, z, seed + down / 2) * 1.3 <= at)
                        level.setBlock(top.offset(x, -down, z), (down == 0 ? RuinsBlocks.FLICKERTURF
                            : RuinsNoise.hash(x + down, z, seed) < 0.75 - down * 0.06 ? RuinsBlocks.FALLSTONE
                            : Blocks.END_STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++)
                if (level.getBlockState(top.offset(x, 0, z)).is(RuinsBlocks.FLICKERTURF))
                    FlickerGrowthFeature.grow(level, random, top.offset(x, 1, z));
        for (int i = random.nextInt(4); i > 0; i--) {
            BlockPos pos = top.offset(random.nextInt(9) - 4, -high - 1 - random.nextInt(6), random.nextInt(9) - 4);
            if (level.isEmptyBlock(pos))
                level.setBlock(pos, RuinsBlocks.DRIFTING_RUBBLE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
