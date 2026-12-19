package io.github.soryyyn.elsewhere.end.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.end.EndGround;
import io.github.soryyyn.elsewhere.end.EndLand;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.jspecify.annotations.Nullable;

/** What grows on a chunk: meadows of grass and beds of petals on turf, with bells among them, and a little on what stands there. */
public class GrassFeature implements Feature {
    public static final MapCodec<GrassFeature> CODEC = MapCodec.unit(GrassFeature::new);
    private static final float ON_STONE = 0.05F;
    /** Where the noise is higher there is a bed of petals. */
    private static final double BED = 0.62;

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
                EndLand land = top < EndGround.NONE_BELOW ? null : EndLand.of(level.getBiome(pos.set(x, top, z)));
                if (land == null)
                    continue;
                double meadow = PlaceNoise.smooth(x / 17.0, z / 17.0, 40), bed = PlaceNoise.smooth(x / 9.0, z / 9.0, 41);
                boolean open = true;
                for (int y = top; y >= EndGround.NONE_BELOW; y--) {
                    BlockState ground = level.getBlockState(pos.set(x, y, z));
                    if (open && ground.is(EndBlocks.GRASS_GROWS_ON)) {
                        BlockState plant = ground.is(land.blocks.turf()) ? onTurf(land.blocks, meadow, bed, random)
                            : random.nextFloat() < ON_STONE ? land.blocks.grass().defaultBlockState() : null;
                        if (plant != null)
                            level.setBlock(pos.above(), plant, Block.UPDATE_CLIENTS);
                    }
                    open = ground.isAir();
                }
            }
        return true;
    }

    private static @Nullable BlockState onTurf(EndBlocks.Set plants, double meadow, double bed, RandomSource random) {
        double deep = (bed - BED) / (1 - BED);
        if (random.nextDouble() < (deep > 0 ? 0.07 : 0.012))
            return plants.bell().defaultBlockState();
        if (random.nextDouble() < deep * 2.5)
            return plants.petals().defaultBlockState().setValue(FlowerBedBlock.AMOUNT, 1 + random.nextInt(deep > 0.3 ? 4 : 2))
                .setValue(FlowerBedBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
        return random.nextDouble() < 0.15 + 0.6 * meadow * meadow ? plants.grass().defaultBlockState() : null;
    }
}
