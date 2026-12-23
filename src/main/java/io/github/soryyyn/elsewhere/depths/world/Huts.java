package io.github.soryyyn.elsewhere.depths.world;

import com.zurrtum.create.AllBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** Where somebody lived: up to three huts that hang on chains under an island, with walkways between them. */
final class Huts {
    /** In chunks. */
    private static final int CELL = 6;
    private static final double SHARE = 0.4;
    private static final int CLEAR = 21, WALL = 3, EAVES = 4;
    private static final BlockState PLANKS = DepthsBlocks.PLUMBWOOD_PLANKS.defaultBlockState();
    private static final BlockState LOG = DepthsBlocks.PLUMBWOOD_LOG.defaultBlockState();
    private static final BlockState FENCE = DepthsBlocks.PLUMBWOOD_FENCE.defaultBlockState();
    private static final BlockState ROOF = Blocks.CUT_COPPER_STAIRS.weathering().exposed().defaultBlockState();
    private static final BlockState LAMP = DepthsBlocks.UMBRITE_LAMP.defaultBlockState();
    private static final BlockState LINE = Blocks.IRON_CHAIN.defaultBlockState();

    private final Pen pen;
    private final Underside underside;
    private final RandomSource random;
    private final Direction to;
    private int y;

    private Huts(Pen pen, Underside underside, RandomSource random) {
        this.pen = pen;
        this.underside = underside;
        this.random = random;
        to = Direction.from2DDataValue(random.nextInt(4));
    }

    /** The chunk in the middle of them draws them all. */
    static void draw(Pen pen, Underside underside, RandomSource random) {
        int cx = pen.x0 >> 4, cz = pen.z0 >> 4;
        if (isMiddle(cx, cz, pen.seed))
            new Huts(pen, underside, random).draw();
    }

    private static boolean isMiddle(int cx, int cz, int seed) {
        int i = Math.floorDiv(cx, CELL), j = Math.floorDiv(cz, CELL);
        return Place.hash(i, 0, j, seed + 50) < SHARE && Math.floorMod(cx, CELL) == (int) (Place.hash(i, 1, j, seed + 50) * CELL)
            && Math.floorMod(cz, CELL) == (int) (Place.hash(i, 2, j, seed + 50) * CELL);
    }

    /** Whether a tree there would grow through them. */
    static boolean isNear(int seed, int x, int z) {
        for (int cx = (x >> 4) - 2; cx <= (x >> 4) + 2; cx++)
            for (int cz = (z >> 4) - 2; cz <= (z >> 4) + 2; cz++)
                if (isMiddle(cx, cz, seed) && Mth.lengthSquared(cx * 16 + 8 - x, cz * 16 + 8 - z) < CLEAR * CLEAR)
                    return true;
        return false;
    }

    private void draw() {
        int side = random.nextBoolean() ? 15 : -15;
        int first = ceiling(-14, 0), second = ceiling(12, 0), third = ceiling(12, side);
        if (first == Underside.NONE || second == Underside.NONE)
            return;
        y = Math.min(first, second) - 11 - random.nextInt(4);
        int lower = -1 - random.nextInt(3), lowest = third == Underside.NONE ? 0 : Math.min(lower - 1 - random.nextInt(3), third - 11 - y);
        boolean all = third != Underside.NONE && lowest > lower - 8;
        Direction beside = side > 0 ? to.getClockWise() : to.getCounterClockWise();
        int away = side > 0 ? -1 : 1, above = ceiling(-14, 14 * away), stand = above == Underside.NONE ? 0 : Math.min(-1, above - 9 - y);
        boolean sheltered = above != Underside.NONE && stand > -6;
        hut(-14, 0, 0, to, sheltered ? beside.getOpposite() : to.getOpposite());
        if (sheltered) {
            walkway(4 * away, 10 * away, -14, false, 0, stand, false);
            dome(-14, stand, 14 * away);
        } else
            walkway(-18, -22, 0, true, 0, -1, true);
        hut(12, lower, 0, to.getOpposite(), beside);
        walkway(-10, 8, 0, true, 0, lower, random.nextInt(3) == 0);
        if (all)
            hut(12, lowest, side, beside.getOpposite(), null);
        walkway(side > 0 ? 4 : -4, side > 0 ? 11 : -11, 12, false, lower, all ? lowest : lower - 2, !all);
    }

    private int x(int out, int side) {
        return pen.x0 + 8 + to.getStepX() * out - to.getStepZ() * side;
    }

    private int z(int out, int side) {
        return pen.z0 + 8 + to.getStepZ() * out + to.getStepX() * side;
    }

    private void put(int out, int up, int side, BlockState state) {
        pen.build(x(out, side), y + up, z(out, side), state);
    }

    /** The lowest stone over a hut, or NONE if it has nothing to hang from. */
    private int ceiling(int out, int side) {
        int low = underside.low(x(out, side), z(out, side));
        for (int u = -4; u <= 4 && low != Underside.NONE; u += 2)
            for (int v = -4; v <= 4; v += 2) {
                int there = underside.low(x(out + u, side + v), z(out + u, side + v));
                if (there != Underside.NONE)
                    low = Math.min(low, there);
            }
        return low;
    }

    private void hut(int out, int up, int side, Direction door, Direction other) {
        for (int u = -EAVES; u <= EAVES; u++)
            for (int v = -EAVES; v <= EAVES; v++) {
                int edge = Math.max(Math.abs(u), Math.abs(v)), across = Math.min(Math.abs(u), Math.abs(v));
                roof(out, up, side, u, v, edge);
                if (edge > WALL)
                    continue;
                boolean corner = across == WALL, beam = edge == WALL || across == 0;
                put(out + u, up, side + v, beam ? lying(Math.abs(v) == WALL || edge != WALL && v == 0) : PLANKS);
                if (edge == WALL && random.nextInt(9) == 0)
                    Underside.vine(pen, random, x(out + u, side + v), y + up - 1, z(out + u, side + v), 1 + random.nextInt(6), random.nextInt(3) == 0);
                Direction faces = Math.abs(u) == WALL ? u > 0 ? to : to.getOpposite() : v > 0 ? to.getClockWise() : to.getCounterClockWise();
                boolean entry = !corner && (faces == door || faces == other);
                for (int i = 1; i <= WALL + 1; i++) {
                    boolean open = entry ? across == 0 && i < 3 : across <= 1 && i == 2;
                    boolean wall = edge == WALL && !open && random.nextInt(corner ? 99 : 16) > 0;
                    put(out + u, up + i, side + v, !wall ? Blocks.AIR.defaultBlockState() : corner ? LOG : PLANKS);
                }
            }
        hang(out, up + EAVES + 2, side);
        for (int i = 4; i <= 6; i++)
            put(out, up + i, side, LINE);
        put(out, up + 3, side, LAMP);
        put(out - 2, up + 1, side - 2, Blocks.BARREL.defaultBlockState());
        pen.fill(x(out - 2, side - 2), y + up + 1, z(out - 2, side - 2), Loot.HUT);
        lampBelow(out, up, side);
    }

    private void lampBelow(int out, int up, int side) {
        int line = 1 + random.nextInt(4);
        for (int i = 1; i <= line; i++)
            put(out, up - i, side, LINE);
        put(out, up - line - 1, side, LAMP);
    }

    /** Four chains from the corners of a floor up to the stone. */
    private void hang(int out, int from, int side) {
        for (int i = 0; i < 4; i++) {
            int u = out + (i % 2 == 0 ? WALL : -WALL), v = side + (i < 2 ? WALL : -WALL), end = from;
            while (end < from + 60 && pen.isAir(x(u, v), y + end, z(u, v)))
                end++;
            for (int high = from; end < from + 60 && high < end; high++)
                put(u, high, v, LINE);
        }
    }

    /**
     * What kept the void away from them: a Void Dome on a cogwheel. What turned it is long gone, but it still works once somebody
     * turns the cogwheel again.
     */
    private void dome(int out, int up, int side) {
        BlockState iron = DepthsBlocks.MOORING_IRON.defaultBlockState();
        for (int u = -WALL; u <= WALL; u++)
            for (int v = -WALL; v <= WALL; v++) {
                boolean frame = Math.max(Math.abs(u), Math.abs(v)) == WALL || u == 0 || v == 0;
                if (frame || random.nextInt(9) > 0)
                    put(out + u, up, side + v, frame ? lying(Math.abs(v) == WALL || Math.abs(u) != WALL && v == 0) : PLANKS);
            }
        hang(out, up + 1, side);
        lampBelow(out, up, side);
        for (int u = -1; u <= 1; u++)
            for (int v = -1; v <= 1; v++)
                if (u == 0 || v == 0)
                    put(out + u, up + 1, side + v, iron);
        put(out, up + 2, side, AllBlocks.COGWHEEL.defaultBlockState());
        put(out, up + 3, side, PressureMachines.VOID_DOME.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        for (int u = -2; u <= 2; u += 4)
            for (int v = -2; v <= 2; v += 4) {
                int high = random.nextInt(3);
                for (int i = 1; i <= high; i++)
                    put(out + u, up + i, side + v, FENCE);
            }
    }

    private BlockState lying(boolean alongOut) {
        return LOG.setValue(RotatedPillarBlock.AXIS, (alongOut ? to : to.getClockWise()).getAxis());
    }

    /** A ring of stairs a layer, each a block further in. */
    private void roof(int out, int up, int side, int u, int v, int edge) {
        int high = up + EAVES + EAVES - edge;
        if (edge == 0) {
            put(out, high - 1, side, PLANKS);
            return;
        }
        if (random.nextInt(14) == 0)
            return;
        Direction alongOut = u > 0 ? to.getOpposite() : to, alongSide = v > 0 ? to.getCounterClockWise() : to.getClockWise();
        boolean corner = Math.abs(u) == Math.abs(v);
        Direction in = Math.abs(u) == edge ? alongOut : alongSide;
        StairsShape shape = !corner ? StairsShape.STRAIGHT : alongSide == in.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        put(out + u, high, side + v, ROOF.setValue(StairBlock.FACING, in).setValue(StairBlock.SHAPE, shape));
    }

    /** It sags between two floors. @param from along its way, and {@code beside} across it */
    private void walkway(int from, int end, int beside, boolean alongOut, int up, int endUp, boolean broken) {
        int length = Math.abs(end - from), step = Integer.signum(end - from);
        int[] halves = new int[length + 1];
        int gap = broken ? length / 2 + random.nextInt(Math.max(1, length / 3)) : length + 9;
        for (int i = 0; i <= length; i++) {
            double part = (i + 1.0) / (length + 2);
            halves[i] = (int) Math.round(2 * (Mth.lerp(part, up, endUp) - length / 6.0 * 4 * part * (1 - part)));
        }
        Direction.Axis axis = (alongOut ? to : to.getClockWise()).getAxis();
        for (int i = 0; i <= length; i++)
            for (int v = -1; v <= 1; v++) {
                boolean missing = length < 6 ? i > 1 + random.nextInt(3) : Math.abs(i - gap) < 2 || random.nextInt(11) == 0;
                if (missing)
                    continue;
                boolean whole = Math.floorMod(halves[i], 2) == 0;
                int high = Math.floorDiv(halves[i] + 1, 2), along = from + i * step;
                int out = alongOut ? along : beside + v, side = alongOut ? beside + v : along;
                put(out, high, side, DepthsBlocks.PLUMBWOOD_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, whole ? SlabType.TOP : SlabType.BOTTOM));
                if (v == 0 || !whole)
                    continue;
                boolean before = i > 0 && halves[i - 1] == halves[i], after = i < length && halves[i + 1] == halves[i];
                boolean forward = step * (alongOut ? to : to.getClockWise()).getAxisDirection().getStep() > 0;
                boolean less = forward ? before : after, more = forward ? after : before;
                put(out, high + 1, side, axis == Direction.Axis.X
                    ? FENCE.setValue(CrossCollisionBlock.WEST, less).setValue(CrossCollisionBlock.EAST, more)
                    : FENCE.setValue(CrossCollisionBlock.NORTH, less).setValue(CrossCollisionBlock.SOUTH, more));
            }
    }
}
