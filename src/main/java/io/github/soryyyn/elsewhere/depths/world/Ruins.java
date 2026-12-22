package io.github.soryyyn.elsewhere.depths.world;

import com.zurrtum.create.AllBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Vector3d;

/**
 * What is left of a place in the Event Horizon that broke apart: a tower, the bridge that led to its door, the gate at the bridge's
 * other end, and a hall beside them. The pieces drifted, but all still face the same way. Hadalite grows through them.
 */
public final class Ruins {
    private static final int CELL = 176, REACH = 52, STOREY = 9;
    private static final double SHARE = 0.7;
    private static final BlockState BRICKS = DepthsBlocks.DRIFTSTONE_BRICKS.defaultBlockState();
    private static final BlockState TRIM = DepthsBlocks.DARK_DRIFTSTONE_BRICKS.defaultBlockState();
    private static final BlockState ROCK = DepthsBlocks.DARK_DRIFTSTONE.defaultBlockState();
    private static final BlockState LAMP = DepthsBlocks.UMBRITE_LAMP.defaultBlockState();

    private final Pen pen;
    private final Direction to;
    private final int x, y, z, seed;

    /** One piece, so far from the middle of them all. */
    private Ruins(Pen pen, BlockPos middle, Direction to, int out, int up, int side) {
        this.pen = pen;
        this.to = to;
        x = middle.getX() + to.getStepX() * out - to.getStepZ() * side;
        y = middle.getY() + up;
        z = middle.getZ() + to.getStepZ() * out + to.getStepX() * side;
        seed = pen.seed + x * 31 + z;
    }

    static void draw(Pen pen) {
        for (int cx = Math.floorDiv(pen.x0 - REACH, CELL); cx <= Math.floorDiv(pen.x0 + 16 + REACH, CELL); cx++)
            for (int cz = Math.floorDiv(pen.z0 - REACH, CELL); cz <= Math.floorDiv(pen.z0 + 16 + REACH, CELL); cz++) {
                BlockPos middle = middle(cx, cz, pen.seed);
                if (middle == null || !pen.touches(middle.getX(), middle.getZ(), REACH))
                    continue;
                Direction to = Direction.from2DDataValue((int) (Place.hash(cx, 5, cz, pen.seed + 40) * 4));
                int slip = (int) (Place.hash(cx, 6, cz, pen.seed + 40) * 9) - 4, side = Place.hash(cx, 7, cz, pen.seed + 40) < 0.5 ? -1 : 1;
                new Ruins(pen, middle, to, -27, 0, 0).tower();
                new Ruins(pen, middle, to, -30, 34, 5 * side).light();
                new Ruins(pen, middle, to, 0, 3, slip / 2).bridge();
                new Ruins(pen, middle, to, 28, slip, -slip).gate();
                new Ruins(pen, middle, to, -16, -9 + slip, 30 * side).hall();
                new Ruins(pen, middle, to, 0, 0, 0).crumbs(side);
            }
    }

    /** The middle of the ones nearest to a place. */
    public static BlockPos nearest(long worldSeed, int x, int z) {
        int seed = Long.hashCode(worldSeed * 0x9E3779B97F4A7C15L);
        BlockPos best = null;
        for (int cx = Math.floorDiv(x, CELL) - 3; cx <= Math.floorDiv(x, CELL) + 3; cx++)
            for (int cz = Math.floorDiv(z, CELL) - 3; cz <= Math.floorDiv(z, CELL) + 3; cz++) {
                BlockPos at = middle(cx, cz, seed);
                if (at != null && (best == null || at.distToLowCornerSqr(x, at.getY(), z) < best.distToLowCornerSqr(x, best.getY(), z)))
                    best = at;
            }
        return best;
    }

    /** Whether a place is so close to a ruin that nothing else should be there. */
    static boolean isNear(int seed, double x, double y, double z) {
        int cx = Math.floorDiv(Mth.floor(x), CELL), cz = Math.floorDiv(Mth.floor(z), CELL);
        for (int i = cx - 1; i <= cx + 1; i++)
            for (int j = cz - 1; j <= cz + 1; j++) {
                BlockPos at = middle(i, j, seed);
                if (at != null && Math.abs(at.getY() - y) < 50 && at.distToLowCornerSqr(x, at.getY(), z) < REACH * REACH)
                    return true;
            }
        return false;
    }

    private static BlockPos middle(int cx, int cz, int seed) {
        if (Place.hash(cx, 0, cz, seed + 40) > SHARE)
            return null;
        return BlockPos.containing((cx + 0.3 + 0.4 * Place.hash(cx, 1, cz, seed + 40)) * CELL, -365 - 70 * Place.hash(cx, 2, cz, seed + 40),
            (cz + 0.3 + 0.4 * Place.hash(cx, 3, cz, seed + 40)) * CELL);
    }

    /** @param out away from the tower, over the bridge */
    private void put(int out, int up, int side, BlockState state) {
        pen.set(x + to.getStepX() * out - to.getStepZ() * side, y + up, z + to.getStepZ() * out + to.getStepX() * side, state);
    }

    private void chest(int out, int up, int side, Direction faces) {
        int px = x + to.getStepX() * out - to.getStepZ() * side, pz = z + to.getStepZ() * out + to.getStepX() * side;
        put(out, up - 1, side, BRICKS);
        put(out, up, side, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, faces));
        if (pen.has(px, pz))
            pen.fill(px, y + up, pz, Loot.RUINS);
    }

    private double noise(double out, double up, double side, double wide) {
        return Place.smooth(out / wide, up / wide, side / wide, seed);
    }

    private boolean gone(int out, int up, int side, double share) {
        return noise(out, up, side, 2.7) > 1 - share;
    }

    private double pick(int which) {
        return Place.hash(which, 1, 1, seed);
    }

    /** The floor, and the ground that was torn out with it. */
    private void ground(int longOut, int longSide, int deep) {
        for (int u = -longOut - 1; u <= longOut + 1; u++)
            for (int v = -longSide - 1; v <= longSide + 1; v++) {
                double far = Math.sqrt(Math.hypot(Mth.square(u / (longOut + 0.5)), Mth.square(v / (longSide + 0.5)))) + (noise(u, 0, v, 3.1) - 0.5) * 0.5;
                if (far > 1)
                    continue;
                boolean worn = Place.hash(u, 3, v, seed) < 0.22;
                put(u, -1, v, worn ? ROCK : Math.floorMod(u, 4) == 0 || Math.floorMod(v, 4) == 0 ? TRIM : BRICKS);
                int down = (int) (deep * (1 - far * far) * (0.5 + noise(u, 9, v, 2.3)));
                for (int i = 2; i <= down + 1; i++)
                    put(u, -i, v, ROCK);
            }
    }

    private void tower() {
        ground(8, 8, 13);
        double broken = pick(1) * Mth.TWO_PI;
        for (int u = -5; u <= 5; u++)
            for (int v = -5; v <= 5; v++) {
                int edge = Math.max(Math.abs(u), Math.abs(v)), across = Math.min(Math.abs(u), Math.abs(v));
                double top = 20 - (u * Math.cos(broken) + v * Math.sin(broken)) * 1.5 + (noise(u, 30, v, 2) - 0.5) * 7;
                for (int up = 0; up < top; up++) {
                    int storey = up % STOREY;
                    boolean post = across >= 4, ledge = storey == STOREY - 1;
                    boolean door = u == 4 && up < 6 && across <= (up == 5 ? 0 : 1);
                    boolean window = edge == 4 && (storey > 1 && storey < 6 && across <= 1 || storey == 6 && across == 0);
                    if (edge == 5 && !post && !ledge || door || window || edge < 4 && !ledge)
                        continue;
                    if (gone(u, up, v, edge < 4 ? 0.5 : 0.2))
                        continue;
                    put(u, up, v, ledge && edge >= 4 ? TRIM : post ? ROCK : BRICKS);
                }
            }
        grown(0, 0, 0, 17 + 5 * pick(2), 0.35);
        grown(-1, 0, 2, 8, 0.8);
        grown(2, 0, -1, 7, 0.9);
        Boulders.clusters(pen, x, y + 6, z, 15, DepthsBlocks.DRIFTSTONE_BRICKS, DepthsBlocks.HADALITE_CLUSTER, 0.035);
    }

    /** The top of the tower, that broke off and drifts above it. Its light was a Singularity before a mirror, that a shaft kept turning. */
    private void light() {
        BlockState iron = DepthsBlocks.MOORING_IRON.defaultBlockState(), copper = Blocks.CUT_COPPER.weathering().exposed().defaultBlockState();
        for (int u = -5; u <= 5; u++)
            for (int v = -5; v <= 5; v++) {
                int edge = Math.max(Math.abs(u), Math.abs(v)), across = Math.min(Math.abs(u), Math.abs(v));
                boolean post = edge == 4 && across == 4;
                if (edge < 5 || !gone(u, 0, v, 0.4))
                    put(u, 0, v, edge == 5 ? TRIM : BRICKS);
                for (int down = 1; edge == 4 && down < (post ? 5 : 3) * noise(u, -down, v, 2) + 1; down++)
                    put(u, -down, v, post ? ROCK : BRICKS);
                for (int up = 1; post && up < 9; up++)
                    put(u, up, v, ROCK);
                if (edge == 5 && across < 5 && Place.hash(u, 8, v, seed) < 0.6)
                    put(u, 1, v, Blocks.IRON_BARS.defaultBlockState());
                if (edge == 3 && across == 3)
                    put(u, 9, v, LAMP);
                int roof = edge > 3 ? 9 : edge > 1 ? 10 : 11;
                if (!gone(u, 9, v, 0.22))
                    put(u, roof, v, copper);
            }
        for (int u = -2; u <= 2; u++)
            for (int v = -2; v <= 2; v++) {
                boolean rim = Math.max(Math.abs(u), Math.abs(v)) == 2, corner = Math.abs(u) == 2 && Math.abs(v) == 2;
                for (int up = 2; up <= 7; up++) {
                    boolean ring = rim && (up == 2 || up == 7);
                    if (ring || corner)
                        put(u, up, v, iron);
                    else if (u == -2)
                        put(u, up, v, DepthsBlocks.DRIFTSILVER_BLOCK.defaultBlockState());
                }
            }
        for (int up = -6; up <= 3; up++)
            put(0, up, 0, AllBlocks.SHAFT.defaultBlockState());
        put(0, 4, 0, LostMachines.SINGULARITY.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        put(0, 1, 0, AllBlocks.LARGE_COGWHEEL.defaultBlockState());
        put(0, -4, 0, AllBlocks.LARGE_COGWHEEL.defaultBlockState());
        chest(-3, 1, 3, to);
    }

    /** A crystal that grew up through the floor. */
    private void grown(int out, int up, int side, double length, double slant) {
        double angle = Place.hash(out, up, side, seed + 1) * Mth.TWO_PI;
        Vector3d along = new Vector3d(Math.cos(angle) * slant, 1, Math.sin(angle) * slant).normalize();
        Boulders.shard(pen, x + to.getStepX() * out - to.getStepZ() * side + 0.5, y + up - 1, z + to.getStepZ() * out + to.getStepX() * side + 0.5,
            0, along, length);
    }

    private void bridge() {
        for (int u = -15; u <= 15; u++) {
            int high = -u * u / 30;
            for (int v = -2; v <= 2; v++) {
                if (Math.abs(u) > 11 + 4 * Place.hash(u > 0 ? 1 : 0, 4, v, seed) || gone(u, 0, v, 0.2))
                    continue;
                boolean edge = Math.abs(v) == 2, post = edge && Math.floorMod(u, 7) == 3;
                put(u, high, v, BRICKS);
                put(u, high - 1, v, TRIM);
                if (Math.abs(u) > 6 && !edge)
                    put(u, high - 2, v, TRIM);
                if (post) {
                    put(u, high + 1, v, ROCK);
                    put(u, high + 2, v, ROCK);
                    if (Place.hash(u, 5, v, seed) < 0.4)
                        put(u, high + 3, v, LAMP);
                } else if (edge && Place.hash(u, 6, v, seed) < 0.7)
                    put(u, high + 1, v, BRICKS);
            }
        }
        for (int u = -1; u <= 1; u++)
            for (int v = -1; v <= 1; v++)
                for (int down = 2; down < 6 + 5 * Place.hash(u, 7, v, seed); down++)
                    put(u, -down, v, ROCK);
        Boulders.clusters(pen, x, y, z, 14, DepthsBlocks.DRIFTSTONE_BRICKS, DepthsBlocks.HADALITE_CLUSTER, 0.02);
    }

    private void gate() {
        ground(5, 9, 10);
        double broken = 0.5 + pick(1) * 1.4;
        for (int u = -1; u <= 1; u++)
            for (int v = -7; v <= 7; v++)
                for (int up = 0; up < 16; up++) {
                    double far = Math.hypot(v, Math.max(0, up - 7)), angle = Math.atan2(up - 7, v);
                    if (far < 3.6 || far > 6.5 || up > 7 && angle > broken && angle < broken + 0.75 || gone(u, up, v, 0.12))
                        continue;
                    put(u, up, v, up == 0 || up == 7 || up > 7 && far > 5.5 ? TRIM : up < 7 && Math.abs(v) > 5 ? ROCK : BRICKS);
                }
        grown(0, 0, pick(2) < 0.5 ? -8 : 8, 8, 0.5);
        Boulders.clusters(pen, x, y + 5, z, 12, DepthsBlocks.DRIFTSTONE_BRICKS, DepthsBlocks.HADALITE_CLUSTER, 0.03);
    }

    private void hall() {
        ground(12, 7, 11);
        for (int v = -5; v <= 4; v += 9) {
            boolean before = false;
            for (int u = -9; u <= 9; u += 6) {
                double chance = Place.hash(u, 8, v, seed);
                boolean whole = chance > 0.4;
                for (int up = 0; up < (whole ? 9 : 2 + chance * 12); up++)
                    for (int i = 0; i < 4; i++)
                        put(u + i % 2, up, v + i / 2, up == 0 || up == 8 ? BRICKS : ROCK);
                for (int i = before ? -5 : 0; whole && i < 2; i++)
                    for (int wide = 0; wide < 2; wide++)
                        put(u + i, 9, v + wide, BRICKS);
                if (whole && before && chance > 0.6) {
                    put(u - 2, 8, v, Blocks.IRON_CHAIN.defaultBlockState());
                    put(u - 2, 7, v, LAMP);
                }
                before = whole;
            }
        }
        for (int v = -6; v <= 6; v++)
            for (int up = 0; up < 3 + 8 * noise(0, 20, v, 3); up++)
                if (!gone(-12, up, v, 0.15))
                    put(-12, up, v, up % 5 == 4 ? TRIM : BRICKS);
        grown(4, 0, 0, 10, 0.6);
        chest(-10, 0, 0, to);
        Boulders.clusters(pen, x, y + 4, z, 14, DepthsBlocks.DARK_DRIFTSTONE, DepthsBlocks.HADALITE_CLUSTER, 0.02);
    }

    /** Bits that broke off and never fell far. */
    private void crumbs(int hall) {
        for (int i = 0; i < 12; i++) {
            int out = (int) (Place.hash(i, 1, 0, seed) * 72) - 36, up = (int) (Place.hash(i, 2, 0, seed) * 32) - 12;
            int side = (int) ((Place.hash(i, 3, 0, seed) * 46 - 16) * hall);
            for (int j = 0; j < 7; j++)
                if (j == 0 || Place.hash(i, 4, j, seed) < 0.35) {
                    Direction beside = Direction.from3DDataValue(Math.max(0, j - 1));
                    boolean first = j == 0;
                    put(out + (first ? 0 : beside.getStepX()), up + (first ? 0 : beside.getStepY()), side + (first ? 0 : beside.getStepZ()),
                        i % 3 == 0 ? TRIM : BRICKS);
                }
        }
    }
}
