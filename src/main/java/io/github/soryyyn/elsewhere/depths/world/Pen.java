package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws in one chunk. What is wider than a chunk is drawn by each chunk it is in, from the same numbers, and the pen leaves
 * out all that lies in the others.
 */
final class Pen {
    /** How far a feature may write beyond its chunk. */
    private static final int REACH = 15;

    final WorldGenLevel level;
    final int x0, z0, seed;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    Pen(WorldGenLevel level, BlockPos origin) {
        this.level = level;
        x0 = origin.getX() & ~15;
        z0 = origin.getZ() & ~15;
        seed = Long.hashCode(level.getSeed() * 0x9E3779B97F4A7C15L);
    }

    boolean has(int x, int z) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }

    /** Whether something this wide round a place lies in this chunk in part. */
    boolean touches(double x, double z, double radius) {
        return x + radius >= x0 && x - radius < x0 + 16 && z + radius >= z0 && z - radius < z0 + 16;
    }

    BlockState get(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    /** Whether there is nothing, or only strands of moss, which anything else that grows or hangs there replaces. */
    boolean isAir(int x, int y, int z) {
        return y > Depth.BOTTOM && (get(x, y, z).isAir() || get(x, y, z).is(DepthsBlocks.UNDERMOSS_STRANDS));
    }

    void set(int x, int y, int z, BlockState state) {
        if (has(x, z) && y > Depth.BOTTOM)
            level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    /** Where there is nothing yet, also a little beyond this chunk. */
    void add(int x, int y, int z, BlockState state) {
        if (reaches(x, z) && isAir(x, y, z))
            level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private boolean reaches(int x, int z) {
        return x >= x0 - REACH && x < x0 + 16 + REACH && z >= z0 - REACH && z < z0 + 16 + REACH;
    }

    /** Whatever is there, also a little beyond this chunk. */
    void build(int x, int y, int z, BlockState state) {
        if (reaches(x, z) && y > Depth.BOTTOM)
            level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    /** Puts loot in the barrel or chest there, if there is one. */
    void fill(int x, int y, int z, Loot loot) {
        if (reaches(x, z))
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(Mth.getSeed(x, y, z) ^ seed), pos.set(x, y, z), loot.table);
    }

    boolean isFull(int x, int y, int z) {
        return has(x, z) && y > Depth.BOTTOM && get(x, y, z).isSolidRender();
    }

    /** On which side of a place in the air something full is, or null. */
    Direction wall(int x, int y, int z) {
        for (Direction side : Direction.values())
            if (isFull(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ()))
                return side;
        return null;
    }
}
