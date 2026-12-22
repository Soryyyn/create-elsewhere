package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.depths.DepthLight;
import io.github.soryyyn.elsewhere.depths.PlumbvineBlock;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The islands from below: End stone turns to Driftstone and hangs down in spikes, with moss, vines and trees on it. Only under enough
 * End stone, away from the edge and as low as the mist round the islands, so that nobody sees any of it from above.
 */
public final class Underside {
    /** No island there. */
    static final int NONE = Integer.MIN_VALUE;
    private static final int HIGHEST = 100, SPIKE_CELL = 11;
    /** How much End stone stays over it at least, and how far in from the edge of the island it begins. */
    public static final int CRUST = 7, EDGE = 4;
    /** How much farther in, and how much thicker the island has to be, for it to hang down all the way. */
    private static final int WHOLE = 6, WHOLE_CRUST = 12;
    private static final int AROUND = 48;
    /** The share of the moss without a vine that has strands. */
    private static final double STRANDS = 0.6;
    /** Where the mist round the islands hides what is below. */
    public static final int HIDDEN = DepthLight.FEET - 1;

    private final Pen pen;
    private final RandomSource random;
    /** The lowest End stone of each column. */
    private final int[] bottoms = new int[256];
    /** Where no island is, in this chunk and those next to it. */
    private final boolean[] open = new boolean[AROUND * AROUND];
    private final double[] grown = new double[256];

    Underside(Pen pen, RandomSource random) {
        this.pen = pen;
        this.random = random;
        for (int i = 0; i < open.length; i++)
            open[i] = pen.level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pen.x0 - 16 + i % AROUND, pen.z0 - 16 + i / AROUND) <= 0;
        for (int i = 0; i < 256; i++) {
            int x = pen.x0 + (i & 15), z = pen.z0 + (i >> 4);
            bottoms[i] = endStone(x, z);
            grown[i] = bottoms[i] == NONE ? 0 : growth(x, z, bottoms[i]);
        }
    }

    private int endStone(int x, int z) {
        if (isOpen(x, z))
            return NONE;
        for (int y = 0; y < HIGHEST; y++)
            if (pen.get(x, y, z).is(Blocks.END_STONE))
                return y;
        return NONE;
    }

    /** The lowest stone there once it hangs down, also in the chunks next to this one, or NONE. */
    int low(int x, int z) {
        int bottom = pen.has(x, z) ? bottoms[(x & 15) | (z & 15) << 4] : endStone(x, z);
        return bottom == NONE ? NONE : bottom - (int) Math.round(hang(x, z, bottom));
    }

    private boolean isOpen(int x, int z) {
        int u = x - pen.x0 + 16, v = z - pen.z0 + 16;
        return u >= 0 && v >= 0 && u < AROUND && v < AROUND && open[u + v * AROUND];
    }

    /** How much of all that there is at a column, from 0 to 1. */
    private double grown(int x, int z, int bottom) {
        return pen.has(x, z) ? grown[(x & 15) | (z & 15) << 4] : growth(x, z, bottom);
    }

    private double growth(int x, int z, int bottom) {
        int thick = 0;
        while (thick < CRUST + WHOLE_CRUST && pen.get(x, bottom + thick, z).is(Blocks.END_STONE))
            thick++;
        double deep = Math.min((thick - CRUST) / (double) WHOLE_CRUST, (HIDDEN + 4 - bottom) / 6.0);
        return deep <= 0 ? 0 : Mth.smoothstep((float) Math.min(deep, Mth.clamp((toEdge(x, z) - EDGE) / WHOLE, 0, 1)));
    }

    /** How far it is from a column of an island to the open void, or a little more than is asked for. */
    double toEdge(int x, int z) {
        int out = EDGE + WHOLE;
        double near = out + 1;
        for (int u = -out; u <= out; u++)
            for (int v = -out; v <= out; v++)
                if (Mth.lengthSquared(u, v) < near * near && isOpen(x + u, z + v))
                    near = Math.sqrt(Mth.lengthSquared(u, v));
        return near;
    }

    /** The lowest End stone there, or -1. */
    int bottom(int x, int z) {
        return pen.has(x, z) ? Math.max(-1, bottoms[(x & 15) | (z & 15) << 4]) : -1;
    }

    void draw() {
        for (int i = 0; i < 256; i++)
            if (bottoms[i] != NONE)
                column(pen.x0 + (i & 15), pen.z0 + (i >> 4), bottoms[i]);
        for (int tries = 0; tries < 2; tries++) {
            int x = pen.x0 + random.nextInt(16), z = pen.z0 + random.nextInt(16);
            if (bottom(x, z) >= 0 && grown(x, z, bottom(x, z)) > 0.5 && random.nextInt(5) < 3 && !Huts.isNear(pen.seed, x, z))
                tree(x, z, random.nextInt(5) < 3);
        }
    }

    private void column(int x, int z, int bottom) {
        if (grown(x, z, bottom) == 0)
            return;
        int low = bottom - (int) Math.round(hang(x, z, bottom));
        int turned = 2 + (int) (Place.smooth(x / 6.0, 0, z / 6.0, pen.seed + 1) * 5);
        for (int y = bottom; y < Math.min(bottom + turned, HIDDEN) && pen.get(x, y + CRUST, z).is(Blocks.END_STONE); y++)
            pen.set(x, y, z, DepthsBlocks.DRIFTSTONE.defaultBlockState());
        for (int y = low; y < bottom; y++)
            pen.set(x, y, z, stone(pen, x, y, z));
        if (Place.smooth(x / 13.0, 0, z / 13.0, pen.seed + 2) > 0.36)
            dress(pen, random, x, low, z, Place.smooth(x / 7.0, 0, z / 7.0, pen.seed + 6) > 0.66 ? 0.3 : 0.025);
    }

    /** How far the stone hangs down there. */
    private double hang(int x, int z, int bottom) {
        double grown = grown(x, z, bottom);
        if (grown == 0)
            return 0;
        double most = Place.smooth(x / 5.0, 0, z / 5.0, pen.seed + 3) * 3;
        int cx = Math.floorDiv(x, SPIKE_CELL), cz = Math.floorDiv(z, SPIKE_CELL);
        for (int i = cx - 1; i <= cx + 1; i++)
            for (int j = cz - 1; j <= cz + 1; j++) {
                double kind = Place.hash(i, 0, j, pen.seed + 4), size = Place.hash(i, 1, j, pen.seed + 4);
                double length = kind < 0.55 ? 4 + size * 7 : kind < 0.9 ? 12 + size * 12 : 26 + size * 22;
                double radius = 2.2 + length / 6.5;
                double far = Math.hypot((i + Place.hash(i, 2, j, pen.seed + 4)) * SPIKE_CELL - x,
                    (j + Place.hash(i, 3, j, pen.seed + 4)) * SPIKE_CELL - z);
                if (far < radius)
                    most = Math.max(most, length * Math.pow(1 - far / radius, 1.35));
            }
        return most * grown;
    }

    static BlockState stone(Pen pen, int x, int y, int z) {
        return Place.smooth(x / 2.4, y / 2.4, z / 2.4, pen.seed + 5) > 0.86 ? DepthsBlocks.DRIFTSILVER_ORE.defaultBlockState()
            : DepthsBlocks.DRIFTSTONE.defaultBlockState();
    }

    /** Moss on the lowest stone of a column, and a vine on that share of them. Strands hang from most of the others. */
    static void dress(Pen pen, RandomSource random, int x, int low, int z, double vines) {
        pen.set(x, low, z, DepthsBlocks.UNDERMOSS.defaultBlockState());
        if (random.nextDouble() > vines) {
            if (Place.hash(x, low, z, pen.seed + 7) < STRANDS && pen.has(x, z))
                pen.add(x, low - 1, z, DepthsBlocks.UNDERMOSS_STRANDS.defaultBlockState());
            return;
        }
        int length = random.nextInt(3) == 0 ? 6 + random.nextInt(14) : 2 + random.nextInt(5);
        vine(pen, random, x, low - 1, z, length, length > 5 && random.nextInt(9) == 0);
    }

    static void vine(Pen pen, RandomSource random, int x, int top, int z, int length, boolean globe) {
        BlockState vine = DepthsBlocks.PLUMBVINE.defaultBlockState();
        for (int i = 0; i < length; i++) {
            if (!pen.isAir(x, top - i, z))
                return;
            boolean last = i == length - 1 || !pen.isAir(x, top - i - 1, z);
            pen.add(x, top - i, z, last && globe ? DepthsBlocks.PLUMBGLOBE.defaultBlockState()
                : vine.setValue(PlumbvineBlock.TIP, last).setValue(PlumbvineBlock.BERRIES, random.nextInt(30) == 0));
        }
    }

    /** A Plumbwood: its trunk hangs straight down, and its crown opens below like a bell. A dead one is a bare trunk with some branches. */
    private void tree(int x, int z, boolean dead) {
        int top = bottom(x, z);
        while (!pen.isAir(x, top, z))
            top--;
        int trunk = 6 + random.nextInt(9), high = 3 + random.nextInt(2);
        double wide = 2.6 + random.nextDouble() * 1.9;
        for (int y = top; y > top - trunk - high - 2; y--)
            if (!pen.isAir(x, y, z))
                return;
        BlockState log = DepthsBlocks.PLUMBWOOD_LOG.defaultBlockState();
        for (int i = 0; i < trunk; i++)
            pen.add(x, top - i, z, log);
        if (dead) {
            for (int i = trunk / 2; i < trunk - 1; i += 1 + random.nextInt(2)) {
                Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                for (int far = 1 + random.nextInt(3); far > 0; far--)
                    pen.add(x + out.getStepX() * far, top - i, z + out.getStepZ() * far, log.setValue(RotatedPillarBlock.AXIS, out.getAxis()));
            }
            return;
        }
        int crown = top - trunk + high, seed = random.nextInt();
        for (int down = 0; down <= high + 1; down++)
            ring(x, crown - down, z, wide * Math.sqrt((down + 0.6) / (high + 1)), down < 2, down - high, seed);
        vine(pen, random, x, top - trunk, z, 2, random.nextInt(3) == 0);
    }

    /** @param hem 0 on the lowest whole layer of a crown, 1 on the ragged one below it */
    private void ring(int midX, int y, int midZ, double radius, boolean full, int hem, int seed) {
        BlockState leaves = DepthsBlocks.PLUMBWOOD_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int out = Mth.ceil(radius);
        for (int x = midX - out; x <= midX + out; x++)
            for (int z = midZ - out; z <= midZ + out; z++) {
                double far = Math.hypot(x - midX, z - midZ);
                if (far > radius || !full && far < radius - 1.6 || hem == 1 && Place.hash(x, 0, z, seed) < 0.45)
                    continue;
                pen.add(x, y, z, leaves);
                if (hem >= 0 && far > radius - 1.4 && random.nextInt(hem == 1 ? 3 : 8) == 0)
                    vine(pen, random, x, y - 1, z, 1 + random.nextInt(4), random.nextInt(14) == 0);
            }
    }
}
