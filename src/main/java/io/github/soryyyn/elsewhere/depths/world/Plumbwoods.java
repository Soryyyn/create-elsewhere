package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plumbwoods grow down from the stone, straight as a plumb line, and their crowns open below like bells. Small ones grow all over the
 * undersides. The old ones stand in groves and reach far down into the Shallows.
 */
final class Plumbwoods {
    private static final int HIGHEST_END = -45, LOWEST_END = -122;
    private static final double GROVE = 0.44, SHARE = 0.9;
    /** How far from the edge of its chunk a trunk stays: the stone over its foot is there only in its own chunk. */
    private static final int INSET = 3;
    private static final int HIGHEST_FOOT = 6;

    private Plumbwoods() {
    }

    /** Somewhere in the chunk, far enough from its edge. */
    static int inset(double share) {
        return INSET + (int) (share * (16 - 2 * INSET));
    }

    static void small(Pen pen, Underside underside, RandomSource random, int x, int z) {
        int top = underside.low(x, z) - 1, trunk = 7 + random.nextInt(8), high = 3 + random.nextInt(2);
        if (!isClear(pen, x, top, z, trunk + 4))
            return;
        column(pen, x, top, z, trunk);
        for (Direction out : Direction.Plane.HORIZONTAL)
            column(pen, x + out.getStepX(), top, z + out.getStepZ(), random.nextInt(4));
        if (random.nextInt(4) > 0)
            crown(pen, random, x, top - trunk + 1, z, 2.7 + random.nextDouble() * 1.6, high, random.nextInt(2) == 0);
        else {
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            branch(pen, random, x, top - trunk / 2, z, out, 2, false);
            branch(pen, random, x, top - trunk / 2 - 2, z, out.getOpposite(), 1, false);
            Underside.vine(pen, random, x, top - trunk, z, 3 + random.nextInt(4), false);
        }
    }

    /** One in most chunks of a grove. */
    static void old(Pen pen, Underside underside, RandomSource random) {
        int cx = pen.x0 >> 4, cz = pen.z0 >> 4, seed = pen.seed + 60;
        int x = pen.x0 + inset(Place.hash(cx, 0, cz, seed)), z = pen.z0 + inset(Place.hash(cx, 1, cz, seed));
        if (Place.smooth(x / 64.0, 0, z / 64.0, seed) < GROVE || Place.hash(cx, 2, cz, seed) > SHARE || underside.bottom(x, z) < 0
            || Huts.isNear(pen.seed, x, z) || Moorings.isNear(pen.seed, x, z))
            return;
        int top = underside.low(x, z) - 1, length = top - (int) Mth.lerp(Place.hash(cx, 3, cz, seed), HIGHEST_END, LOWEST_END);
        if (!isClear(pen, x, top, z, length + 8))
            return;
        column(pen, x, top, z, length);
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Direction next = out.getClockWise();
            int dx = out.getStepX(), dz = out.getStepZ();
            column(pen, x + dx, top, z + dz, (int) (length * (0.35 + random.nextDouble() * 0.35)));
            column(pen, x + dx + next.getStepX(), top, z + dz + next.getStepZ(), 5 + random.nextInt(9));
            column(pen, x + 2 * dx, top, z + 2 * dz, 2 + random.nextInt(5));
        }
        Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int down = 14 + random.nextInt(8); down < length - 16; down += 9 + random.nextInt(9)) {
            branch(pen, random, x, top - down, z, out, 3 + random.nextInt(2), random.nextInt(5) > 0);
            out = random.nextBoolean() ? out.getClockWise() : out.getOpposite();
        }
        crown(pen, random, x, top - length + 1, z, 4.3 + random.nextDouble() * 1.2, 5, true);
    }

    private static boolean isClear(Pen pen, int x, int top, int z, int length) {
        for (int y = top; y > top - length; y--)
            if (!isFree(pen, x, y, z))
                return false;
        return true;
    }

    /** Wood also takes the place of a vine: else the tree would hang from the end of it. */
    private static boolean isFree(Pen pen, int x, int y, int z) {
        return pen.isAir(x, y, z) || pen.get(x, y, z).is(DepthsBlocks.PLUMBVINE) || pen.get(x, y, z).is(DepthsBlocks.PLUMBGLOBE);
    }

    /** Wood from the stone over it down to that far under the top of the trunk. */
    private static void column(Pen pen, int x, int top, int z, int length) {
        int from = top;
        while (from < top + HIGHEST_FOOT && isFree(pen, x, from + 1, z))
            from++;
        if (from == top + HIGHEST_FOOT)
            from = top;
        for (int y = from; y > top - length; y--)
            if (isFree(pen, x, y, z))
                pen.build(x, y, z, DepthsBlocks.PLUMBWOOD_LOG.defaultBlockState());
    }

    /** It leaves the trunk level and then hangs down too, with a small crown over all of its end or a vine under it. */
    private static void branch(Pen pen, RandomSource random, int x, int y, int z, Direction out, int far, boolean crown) {
        BlockState log = DepthsBlocks.PLUMBWOOD_LOG.defaultBlockState();
        for (int i = 1; i < far; i++)
            pen.add(x + out.getStepX() * i, y, z + out.getStepZ() * i, log.setValue(RotatedPillarBlock.AXIS, out.getAxis()));
        int endX = x + out.getStepX() * far, endZ = z + out.getStepZ() * far, down = crown ? 3 : 2;
        for (int i = 0; i < down; i++)
            pen.add(endX, y - i, endZ, log);
        if (crown)
            crown(pen, random, endX, y - down + 1, endZ, 2.3 + random.nextDouble() * 0.8, down + 1, random.nextInt(3) == 0);
        else
            Underside.vine(pen, random, endX, y - down, endZ, 2 + random.nextInt(5), false);
    }

    /** A bell of leaves over the end of a trunk, hollow, with a scalloped hem. A globe can hang in it like a clapper. */
    private static void crown(Pen pen, RandomSource random, int midX, int low, int midZ, double radius, int high, boolean globe) {
        BlockState leaves = DepthsBlocks.PLUMBWOOD_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int out = Mth.ceil(radius);
        long scallops = Math.round(radius * 1.6);
        for (int down = 0; down <= high; down++) {
            boolean hem = down == high;
            double wide = radius * Math.sqrt(Math.min(1, (down + 0.7) / (high - 0.3)));
            int y = low + high - 1 - down;
            for (int x = -out; x <= out; x++)
                for (int z = -out; z <= out; z++) {
                    double far = Math.hypot(x, z);
                    boolean rim = far > wide - 1.1;
                    if (far > wide || down > 1 && far < wide - 1.6 || hem && (!rim || Math.sin(Mth.atan2(z, x) * scallops) < -0.2))
                        continue;
                    pen.add(midX + x, y, midZ + z, leaves);
                    if (hem && random.nextInt(4) == 0)
                        Underside.vine(pen, random, midX + x, y - 1, midZ + z, 1 + random.nextInt(4), false);
                }
        }
        Underside.vine(pen, random, midX, low - 1, midZ, high - 1, globe);
    }
}
