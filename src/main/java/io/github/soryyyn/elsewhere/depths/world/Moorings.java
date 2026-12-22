package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Chains as thick as a house that hold the islands. They go down into the Event Horizon; some broke long ago. */
final class Moorings {
    static final int PITCH = 9;
    private static final int CELL = 112, LONG = 13, HALF = 4, CLEAR = 30;
    private static final double SHARE = 0.55;

    private Moorings() {
    }

    /** The chunk that a chain hangs in the middle of draws all of it. */
    static void draw(Pen pen, Underside underside, RandomSource random) {
        int cx = Math.floorDiv(pen.x0, CELL), cz = Math.floorDiv(pen.z0, CELL);
        int x = middle(cx, cz, 0, pen.seed), z = middle(cz, cx, 1, pen.seed);
        int from = underside.bottom(x, z);
        if (from < 0 || !isHere(cx, cz, pen.seed))
            return;
        int end = -90 - (int) (Place.hash(cx, 2, cz, pen.seed + 20) * 330);
        while (end < -300 && Ruins.isNear(pen.seed, x, end, z))
            end += PITCH;
        if (end < -240 && Place.hash(cx, 3, cz, pen.seed + 20) < 0.85)
            LostRig.draw(pen, random, x, -150 - random.nextInt(70), z);
        chain(pen, x, from + 3, z, end, true);
    }

    private static boolean isHere(int cx, int cz, int seed) {
        return Place.hash(cx, 4, cz, seed + 20) < SHARE;
    }

    private static int middle(int cell, int other, int axis, int seed) {
        return cell * CELL + (int) (Place.hash(cell, axis, other, seed + 20) * (CELL / 16)) * 16 + 8;
    }

    /** Whether a rock there would hide a chain, or what is built on it. */
    static boolean isNear(int seed, double x, double z) {
        int cx = Math.floorDiv(Mth.floor(x), CELL), cz = Math.floorDiv(Mth.floor(z), CELL);
        for (int i = cx - 1; i <= cx + 1; i++)
            for (int j = cz - 1; j <= cz + 1; j++)
                if (isHere(i, j, seed) && Mth.lengthSquared(middle(i, j, 0, seed) - x, middle(j, i, 1, seed) - z) < CLEAR * CLEAR)
                    return true;
        return false;
    }

    static void chain(Pen pen, int x, int top, int z, int end, boolean broken) {
        boolean across = false;
        for (int y = top; y > end; y -= PITCH) {
            link(pen, x, y, z, across, broken && y - PITCH <= end);
            across = !across;
        }
    }

    private static void link(Pen pen, int midX, int top, int midZ, boolean across, boolean open) {
        BlockState iron = DepthsBlocks.MOORING_IRON.defaultBlockState();
        for (int down = 0; down < LONG; down++)
            for (int u = -HALF; u <= HALF; u++) {
                double round = Math.hypot(Math.max(0, Math.abs(down - (LONG - 1) / 2.0) - 2.6), u);
                if (round > HALF + 0.3 || round < HALF - 1.8 || open && u > 0 && down > 5)
                    continue;
                for (int v = -1; v <= 0; v++)
                    pen.add(midX + (across ? v : u), top - down, midZ + (across ? u : v), iron);
            }
    }
}
