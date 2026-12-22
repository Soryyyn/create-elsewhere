package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Columns of rock in the Lightless, as tall as a tower and more, in groups, with ledges all the way down. Umbrite shows in a crack of some. */
final class Stacks {
    private static final int CELL = 56, REACH = 40, CLEAR = 26, LEDGE = 9;
    private static final double SHARE = 0.7;

    private Stacks() {
    }

    static void draw(Pen pen) {
        for (int cx = Math.floorDiv(pen.x0 - REACH, CELL); cx <= Math.floorDiv(pen.x0 + 16 + REACH, CELL); cx++)
            for (int cz = Math.floorDiv(pen.z0 - REACH, CELL); cz <= Math.floorDiv(pen.z0 + 16 + REACH, CELL); cz++) {
                if (!isHere(cx, cz, pen.seed))
                    continue;
                int seed = pen.seed + 80 + cx * 31 + cz * 17, more = (int) (Place.hash(cx, 5, cz, pen.seed + 80) * 4);
                double x = middle(cx, cz, 0, pen.seed), z = middle(cz, cx, 1, pen.seed), wide = 6 + 6 * Place.hash(cx, 6, cz, pen.seed + 80);
                column(pen, x, z, wide, seed, Place.hash(cx, 7, cz, pen.seed + 80) < 0.8);
                for (int i = 0; i < more; i++) {
                    double way = Place.hash(i, 1, 0, seed) * Math.PI * 2, thin = 2.5 + 3 * Place.hash(i, 2, 0, seed);
                    double out = wide + thin + 5 * Place.hash(i, 3, 0, seed);
                    column(pen, x + Math.cos(way) * out, z + Math.sin(way) * out, thin, seed + 5 + i, Place.hash(i, 4, 0, seed) < 0.35);
                }
            }
    }

    private static boolean isHere(int cx, int cz, int seed) {
        if (Place.hash(cx, 4, cz, seed + 80) > SHARE)
            return false;
        double x = middle(cx, cz, 0, seed), z = middle(cz, cx, 1, seed);
        for (int i = 0; i < 9; i++)
            if (Moorings.isNear(seed, x + (i % 3 - 1) * 14, z + (i / 3 - 1) * 14))
                return false;
        return true;
    }

    private static double middle(int cell, int other, int axis, int seed) {
        return (cell + 0.15 + 0.7 * Place.hash(cell, axis, other, seed + 80)) * CELL;
    }

    /** Whether a rock there would grow into one. */
    static boolean isNear(int seed, double x, double z) {
        int cx = Math.floorDiv(Mth.floor(x), CELL), cz = Math.floorDiv(Mth.floor(z), CELL);
        for (int i = cx - 1; i <= cx + 1; i++)
            for (int j = cz - 1; j <= cz + 1; j++)
                if (isHere(i, j, seed) && Mth.lengthSquared(middle(i, j, 0, seed) - x, middle(j, i, 1, seed) - z) < CLEAR * CLEAR)
                    return true;
        return false;
    }

    private static void column(Pen pen, double midX, double midZ, double wide, int seed, boolean cracked) {
        double most = wide * 1.6;
        if (!pen.touches(midX, midZ, most))
            return;
        double half = Math.min(82, wide * 5 + 22 * Place.hash(1, 0, 0, seed));
        double midY = Depth.LIGHTLESS.top - 12 - half - Place.hash(2, 0, 0, seed) * Math.max(0, 176 - 2 * half);
        double way = Place.hash(3, 0, 0, seed) * Math.PI, nx = Math.cos(way), nz = Math.sin(way);
        BlockState rock = DepthsBlocks.DARK_DRIFTSTONE.defaultBlockState(), umbrite = DepthsBlocks.UMBRITE_BLOCK.defaultBlockState();
        for (int x = Math.max(pen.x0, Mth.floor(midX - most)); x <= Math.min(pen.x0 + 15, Mth.ceil(midX + most)); x++)
            for (int z = Math.max(pen.z0, Mth.floor(midZ - most)); z <= Math.min(pen.z0 + 15, Mth.ceil(midZ + most)); z++) {
                double far = Math.hypot(x - midX, z - midZ);
                if (far > most)
                    continue;
                int slip = (int) (Place.smooth(x / 7.0, 0, z / 7.0, seed) * 8);
                for (int y = Mth.floor(midY - half); y <= midY + half; y++) {
                    double up = (y - midY) / half, ledge = 0.72 + 0.5 * Place.hash(Math.floorDiv(y + slip, LEDGE), 9, 0, seed);
                    double edge = wide * ledge * Math.sqrt(Math.max(0, 1 - up * up * up * up));
                    double in = edge - far - (Place.smooth(x / 4.0, y / 15.0, z / 4.0, seed) - 0.5) * wide * 0.7;
                    if (in < 0)
                        continue;
                    double off = (x - midX) * nx + (z - midZ) * nz + (Place.smooth(0, y / 9.0, 0, seed + 1) - 0.5) * 9;
                    pen.set(x, y, z, cracked && in < 2.5 && Math.abs(off) < 0.8 && Math.abs(up) < 0.8 && Place.smooth(1, y / 6.0, 0, seed + 2) > 0.38 ? umbrite : rock);
                }
            }
        if (cracked)
            Boulders.clusters(pen, midX, midY, midZ, half, DepthsBlocks.UMBRITE_BLOCK, DepthsBlocks.UMBRITE_CLUSTER, 0.2);
    }
}
