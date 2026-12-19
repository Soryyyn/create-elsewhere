package io.github.soryyyn.elsewhere.ruins.world;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Flickerturf and Flickergrass round the foot of a ruin. */
final class Overgrowth {
    /** How far over and under the middle of a ruin it grows. */
    private static final int HIGH = 8;

    private Overgrowth() {
    }

    /** All of the End stone up to one distance from the middle, and patches up to another, as far as it is in the box. */
    static void grow(WorldGenLevel level, RandomSource random, BlockPos middle, int whole, int far, BoundingBox box) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), middle.getX() - far); x <= Math.min(box.maxX(), middle.getX() + far); x++)
            for (int z = Math.max(box.minZ(), middle.getZ() - far); z <= Math.min(box.maxZ(), middle.getZ() + far); z++) {
                double left = (far - Math.hypot(x - middle.getX(), z - middle.getZ())) / (far - whole);
                if (Math.min(left, 1) + (RuinsNoise.smooth(x / 3.5, z / 3.5, 30) - 0.5) * 0.9 < 0.5)
                    continue;
                for (int y = middle.getY() - HIGH; y <= middle.getY() + HIGH; y++) {
                    BlockState ground = level.getBlockState(pos.set(x, y, z));
                    if (!ground.is(RuinsBlocks.FLICKER_GROWS_ON) || !level.isEmptyBlock(pos.above()))
                        continue;
                    boolean turf = ground.is(Blocks.END_STONE) || ground.is(RuinsBlocks.FLICKERTURF);
                    if (turf)
                        level.setBlock(pos, RuinsBlocks.FLICKERTURF.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (random.nextFloat() < (turf ? 0.4F : 0.05F))
                        level.setBlock(pos.above(), RuinsBlocks.FLICKERGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
    }
}
