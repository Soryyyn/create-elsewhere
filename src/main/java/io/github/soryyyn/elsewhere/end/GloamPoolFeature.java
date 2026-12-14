package io.github.soryyyn.elsewhere.end;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * A Gloam pool sunk into the ground: a round blob of Gloam source blocks, one to three deep, its surface a block
 * below the lowest ground under it (the ground above is dug out, on a slope of up to 3 blocks). Its surface is never smaller than {@link #MIN_SURFACE} blocks, enough for a Hose Pulley
 * to pump it forever (GloamBottomlessMixin). It only replaces solid ground with solid ground all round, so it never
 * spills over an island's edge; where that fails nothing is placed. Now and then a Carved Vestige stands on its rim.
 * Vanilla's lake feature is deprecated in 26.3, so this is our own.
 */
public record GloamPoolFeature() implements Feature {
    public static final MapCodec<GloamPoolFeature> CODEC = MapCodec.unit(GloamPoolFeature::new);
    /** The fewest Gloam blocks on a pool's surface: the smallest pool is a circle of radius 4. */
    public static final int MIN_SURFACE = 45;
    private static final int REACH = 11;

    @Override
    public MapCodec<GloamPoolFeature> codec() {
        return CODEC;
    }

    /** {@code origin} is the first air above the ground. */
    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        if (origin.getY() - 8 <= level.getMinY())
            return false;
        // ellipses: a main one (radius 4 to 6.5) and up to 3 lobes off it, centred inside it
        List<double[]> blobs = new ArrayList<>();
        double rx = 4 + random.nextDouble() * 2.5;
        double rz = 4 + random.nextDouble() * 2.5;
        blobs.add(new double[] {0, 0, rx, rz});
        for (int i = random.nextInt(4); i > 0; i--)
            blobs.add(new double[] {(random.nextDouble() * 2 - 1) * rx * 0.6, (random.nextDouble() * 2 - 1) * rz * 0.6,
                2.5 + random.nextDouble() * 1.5, 2.5 + random.nextDouble() * 1.5});
        // each column's depth (3 in the middle, 1 at the edge) and its ground
        Long2IntOpenHashMap depths = new Long2IntOpenHashMap();
        Long2IntOpenHashMap grounds = new Long2IntOpenHashMap();
        int surface = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                double nearest = Double.MAX_VALUE;
                for (double[] blob : blobs) {
                    double x = (dx - blob[0]) / blob[2];
                    double z = (dz - blob[1]) / blob[3];
                    nearest = Math.min(nearest, x * x + z * z);
                }
                if (nearest >= 1)
                    continue;
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                int ground = ground(level, x, z, origin.getY());
                if (ground == Integer.MIN_VALUE)
                    return false;
                long column = BlockPos.asLong(x, 0, z);
                depths.put(column, nearest < 0.3 ? 3 : nearest < 0.65 ? 2 : 1);
                grounds.put(column, ground);
                surface = Math.min(surface, ground);
                highest = Math.max(highest, ground);
            }
        }
        // a hollow: the Gloam a block under the lowest ground, on a slope of at most 3
        if (highest - surface > 3)
            return false;
        // the Gloam replaces only solid ground, and everything round it that isn't Gloam is solid too
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (Long2IntOpenHashMap.Entry column : depths.long2IntEntrySet()) {
            int x = BlockPos.getX(column.getLongKey());
            int z = BlockPos.getZ(column.getLongKey());
            for (int y = surface - column.getIntValue(); y < surface; y++) {
                pos.set(x, y, z);
                if (!solidGround(level.getBlockState(pos)))
                    return false;
                for (Direction side : Direction.values()) {
                    if (side == Direction.UP)
                        continue;
                    next.setWithOffset(pos, side);
                    if (!isGloam(depths, surface, next) && !solidGround(level.getBlockState(next)))
                        return false;
                }
            }
        }
        BlockState gloam = ElsewhereFluids.GLOAM.defaultFluidState().createLegacyBlock();
        for (Long2IntOpenHashMap.Entry column : depths.long2IntEntrySet()) {
            int x = BlockPos.getX(column.getLongKey());
            int z = BlockPos.getZ(column.getLongKey());
            for (int y = grounds.get(column.getLongKey()); y >= surface; y--)
                level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            for (int y = surface - column.getIntValue(); y < surface; y++)
                level.setBlock(pos.set(x, y, z), gloam, 2);
        }
        if (random.nextInt(3) == 0)
            carvedVestige(level, random, depths, origin.getY());
        return true;
    }

    /** The top solid block of the column near {@code y}, or {@link Integer#MIN_VALUE} if there is none or Gloam. */
    private static int ground(WorldGenLevel level, int x, int z, int y) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y + 4, z);
        for (; pos.getY() >= y - 6; pos.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(pos);
            if (state.liquid())
                return Integer.MIN_VALUE;
            if (state.isSolid())
                return pos.getY();
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isGloam(Long2IntOpenHashMap depths, int ground, BlockPos pos) {
        int depth = depths.getOrDefault(BlockPos.asLong(pos.getX(), 0, pos.getZ()), 0);
        return pos.getY() < ground && pos.getY() >= ground - depth;
    }

    private static boolean solidGround(BlockState state) {
        return state.isSolid() && !state.liquid() && !state.hasBlockEntity();
    }

    /** A Carved Vestige on the rim, standing on the ground or sunk into it. */
    private static void carvedVestige(WorldGenLevel level, RandomSource random, Long2IntOpenHashMap depths, int y) {
        List<BlockPos> rim = new ArrayList<>();
        for (long column : depths.keySet()) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = BlockPos.of(column).relative(side);
                if (!depths.containsKey(BlockPos.asLong(beside.getX(), 0, beside.getZ())))
                    rim.add(beside);
            }
        }
        BlockPos column = rim.get(random.nextInt(rim.size()));
        int ground = ground(level, column.getX(), column.getZ(), y);
        if (ground == Integer.MIN_VALUE)
            return;
        BlockPos spot = column.atY(ground);
        if (!solidGround(level.getBlockState(spot)) || !level.getBlockState(spot.above()).isAir())
            return;
        level.setBlock(random.nextBoolean() ? spot : spot.above(), ElsewhereBlocks.CARVED_VESTIGE.defaultBlockState(),
            2);
    }
}
