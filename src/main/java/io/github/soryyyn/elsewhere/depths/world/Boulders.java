package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

/**
 * Rocks that drift in the void. In the Shallows they are islets with moss below, in the Lightless some are split open with Umbrite
 * inside. In the Event Horizon they are Tidestone that comes apart downwards, and Hadalite grows out of them.
 */
final class Boulders {
    private static final int WIDE = 44, HIGH = 36, LARGEST = 34;

    private Boulders() {
    }

    static void draw(Pen pen, RandomSource plants) {
        for (int cy = Math.floorDiv(Depth.BOTTOM, HIGH); cy <= Math.floorDiv(-24, HIGH); cy++)
            for (int cx = Math.floorDiv(pen.x0 - WIDE, WIDE); cx <= Math.floorDiv(pen.x0 + 16 + WIDE, WIDE); cx++)
                for (int cz = Math.floorDiv(pen.z0 - WIDE, WIDE); cz <= Math.floorDiv(pen.z0 + 16 + WIDE, WIDE); cz++)
                    boulder(pen, plants, cx, cy, cz);
    }

    private static void boulder(Pen pen, RandomSource plants, int cx, int cy, int cz) {
        RandomSource random = RandomSource.createThreadLocalInstance(pen.seed * 31L + Mth.getSeed(cx, cy, cz));
        random.nextLong();
        double x = (cx + random.nextDouble()) * WIDE, y = (cy + random.nextDouble()) * HIGH, z = (cz + random.nextDouble()) * WIDE;
        Depth depth = Depth.at(y);
        double chance = random.nextDouble(), size = random.nextDouble();
        if (chance > (depth == Depth.SHALLOWS ? 0.36 : depth == Depth.LIGHTLESS ? 0.36 : 0.34) || y < Depth.BOTTOM + 20 || y > -20
            || !pen.touches(x, z, LARGEST) || depth != Depth.SHALLOWS && (Moorings.isNear(pen.seed, x, z) || Ruins.isNear(pen.seed, x, y, z))
            || depth == Depth.LIGHTLESS && Stacks.isNear(pen.seed, x, z))
            return;
        double radius = depth == Depth.SHALLOWS ? 3 + size * size * 8 : 3.5 + size * size * size * 15;
        boolean split = depth == Depth.LIGHTLESS && radius > 4.5 && random.nextInt(5) < 4;
        Vector3d cut = new Vector3d(random.nextGaussian(), random.nextGaussian() * 0.5 - 0.25, random.nextGaussian()).normalize();
        rock(pen, plants, new Vector3d(x, y, z), radius, depth, split ? cut : null);
        if (split)
            clusters(pen, x, y, z, radius * 0.5 + 0.5, DepthsBlocks.UMBRITE_BLOCK, DepthsBlocks.UMBRITE_CLUSTER, 0.4);
        if (split && radius > 7.5 && random.nextInt(3) == 0)
            Digging.draw(pen, new Vector3d(x, y, z), radius, cut);
        if (depth == Depth.EVENT_HORIZON)
            torn(pen, x, y, z, radius);
        if (depth == Depth.EVENT_HORIZON && radius > 4.5) {
            for (int i = random.nextInt(3) == 0 ? 3 + random.nextInt(3) : 0; i > 0; i--)
                shard(pen, x, y, z, radius, new Vector3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize(),
                    4 + random.nextDouble() * radius);
            clusters(pen, x, y, z, radius + 3, DepthsBlocks.TIDESTONE, DepthsBlocks.HADALITE_CLUSTER, 0.03);
        }
    }

    /** What the deep pulled off a rock: pieces below it, each smaller, longer and farther from the last, that all bend the same way. */
    private static void torn(Pen pen, double x, double y, double z, double radius) {
        int seed = pen.seed + (int) (x * 5 + z * 11);
        double way = Place.smooth(x / 160, 0, z / 160, pen.seed + 70) * Math.PI * 4, size = radius * 0.62, at = y - radius * 1.5, gap = 1;
        BlockState stone = DepthsBlocks.TIDESTONE.defaultBlockState();
        for (int piece = 0; size > 0.55 && piece < 16; piece++) {
            double high = size * (1.1 + piece * 0.3), out = Math.pow((y - at) / 26, 2) * 7;
            at -= high;
            double midX = x + Math.cos(way) * out + (Place.hash(piece, 0, 0, seed) - 0.5) * radius * 0.5;
            double midZ = z + Math.sin(way) * out + (Place.hash(piece, 1, 0, seed) - 0.5) * radius * 0.5;
            if (out > LARGEST - 6 || Ruins.isNear(pen.seed, midX, at, midZ))
                return;
            int reach = Mth.ceil(size);
            if (pen.touches(midX, midZ, reach + 1))
                for (int px = Mth.floor(midX) - reach; px <= Mth.floor(midX) + reach; px++)
                    for (int pz = Mth.floor(midZ) - reach; pz <= Mth.floor(midZ) + reach; pz++)
                        for (int py = Mth.floor(at - high); py <= Mth.ceil(at + high); py++) {
                            double up = (py - at) / high, wide = size * (up > 0 ? Math.sqrt(1 - Math.min(1, up * up)) : 1 + up);
                            double far = Math.hypot(px + 0.5 - midX, pz + 0.5 - midZ) + (Place.hash(px, py / 3, pz, seed) - 0.5) * 0.9;
                            if (Math.abs(up) <= 1 && far < Math.max(0.6, wide))
                                pen.set(px, py, pz, stone);
                        }
            at -= high + gap;
            gap += 0.8;
            size *= 0.8;
        }
    }

    /** @param cut which way it is split open, or null */
    private static void rock(Pen pen, RandomSource plants, Vector3d mid, double radius, Depth depth, Vector3d cut) {
        double below = depth == Depth.LIGHTLESS ? 1.15 : 0.62;
        int out = Mth.ceil(radius * 1.35), deep = Mth.ceil(radius * 1.35 / Math.min(1, below)), seed = pen.seed + (int) (mid.x * 7 + mid.z * 13 + mid.y);
        BlockState dark = (depth == Depth.EVENT_HORIZON ? DepthsBlocks.TIDESTONE : DepthsBlocks.DARK_DRIFTSTONE).defaultBlockState();
        boolean islet = depth == Depth.SHALLOWS;
        for (int x = Math.max(pen.x0, Mth.floor(mid.x) - out); x <= Math.min(pen.x0 + 15, Mth.floor(mid.x) + out); x++)
            for (int z = Math.max(pen.z0, Mth.floor(mid.z) - out); z <= Math.min(pen.z0 + 15, Mth.floor(mid.z) + out); z++) {
                int low = Integer.MAX_VALUE;
                for (int y = Mth.floor(mid.y) + out; y >= Mth.floor(mid.y) - deep; y--) {
                    double dx = x - mid.x, dy = y - mid.y, dz = z - mid.z, flat = dy < 0 ? below : islet ? 1.5 : 1.15;
                    double far = Mth.length(dx, dy * flat, dz) + (Place.smooth(x / 4.2, y / 4.2, z / 4.2, seed) - 0.5) * radius * 0.75;
                    if (far > radius)
                        continue;
                    if (cut != null && (cut.dot(dx, dy, dz) > radius * 0.42 || far < radius * 0.5))
                        continue;
                    boolean lining = cut != null && far < radius * 0.5 + 1.5;
                    pen.set(x, y, z, islet ? Underside.stone(pen, x, y, z) : lining ? DepthsBlocks.UMBRITE_BLOCK.defaultBlockState() : dark);
                    low = y;
                }
                if (islet && low != Integer.MAX_VALUE)
                    Underside.dress(pen, plants, x, low, z, 0.14);
            }
    }

    /** A crystal as big as a tree, that tapers to a point. */
    static void shard(Pen pen, double x, double y, double z, double from, Vector3d along, double length) {
        double thick = 0.7 + length / 11;
        for (double at = from * 0.6; at < from + length; at += 0.35) {
            double radius = thick * Math.min(1, (from + length - at) / (length * 0.75));
            double midX = x + along.x * at, midY = y + along.y * at, midZ = z + along.z * at;
            int out = Mth.ceil(radius);
            if (!pen.touches(midX, midZ, out + 1))
                continue;
            for (int px = Mth.floor(midX) - out; px <= Mth.floor(midX) + out; px++)
                for (int py = Mth.floor(midY) - out; py <= Mth.floor(midY) + out; py++)
                    for (int pz = Mth.floor(midZ) - out; pz <= Mth.floor(midZ) + out; pz++)
                        if (Mth.lengthSquared(px + 0.5 - midX, py + 0.5 - midY, pz + 0.5 - midZ) <= Math.max(0.3, radius * radius)
                            && pen.has(px, pz) && pen.isAir(px, py, pz))
                            pen.set(px, py, pz, DepthsBlocks.HADALITE_BLOCK.defaultBlockState());
        }
    }

    /** Small crystals in the air round a place, on that share of the sides of {@code on}. */
    static void clusters(Pen pen, double midX, double midY, double midZ, double radius, Block on, Block cluster, double share) {
        int out = Mth.ceil(radius);
        for (int x = Math.max(pen.x0, Mth.floor(midX) - out); x <= Math.min(pen.x0 + 15, Mth.floor(midX) + out); x++)
            for (int z = Math.max(pen.z0, Mth.floor(midZ) - out); z <= Math.min(pen.z0 + 15, Mth.floor(midZ) + out); z++)
                for (int y = Mth.floor(midY) - out; y <= Mth.floor(midY) + out; y++) {
                    if (Place.hash(x, y, z, pen.seed + 9) > share || !pen.isAir(x, y, z))
                        continue;
                    Direction wall = pen.wall(x, y, z);
                    if (wall != null && pen.get(x + wall.getStepX(), y + wall.getStepY(), z + wall.getStepZ()).is(on))
                        pen.set(x, y, z, cluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, wall.getOpposite()));
                }
    }
}
