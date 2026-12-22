package io.github.soryyyn.elsewhere.depths.world;

import com.zurrtum.create.AllBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.joml.Vector3d;

/** Where somebody dug Umbrite out of a split rock: a deck at its opening with rails on it, a Resonator aimed at the rock, and a crane with a bucket. */
final class Digging {
    private static final int HALF = 2, CRANE = 6;
    private static final BlockState LOG = DepthsBlocks.PLUMBWOOD_LOG.defaultBlockState();
    private static final BlockState LAMP = DepthsBlocks.UMBRITE_LAMP.defaultBlockState();
    private static final BlockState LINE = Blocks.IRON_CHAIN.defaultBlockState();

    private final Pen pen;
    private final Direction to;
    private final int x, y, z, seed;

    private Digging(Pen pen, Vector3d middle, double radius, Vector3d cut) {
        this.pen = pen;
        to = Math.abs(cut.x) > Math.abs(cut.z) ? cut.x > 0 ? Direction.EAST : Direction.WEST : cut.z > 0 ? Direction.SOUTH : Direction.NORTH;
        x = Mth.floor(middle.x);
        y = Mth.floor(middle.y - radius * 0.3);
        z = Mth.floor(middle.z);
        seed = pen.seed + x * 31 + z;
    }

    /** @param cut which way the rock is open */
    static void draw(Pen pen, Vector3d middle, double radius, Vector3d cut) {
        new Digging(pen, middle, radius, cut).draw((int) (radius * 0.4), Mth.ceil(radius) + 5);
    }

    private int x(int out, int side) {
        return x + to.getStepX() * out - to.getStepZ() * side;
    }

    private int z(int out, int side) {
        return z + to.getStepZ() * out + to.getStepX() * side;
    }

    private void put(int out, int up, int side, BlockState state) {
        int px = x(out, side), pz = z(out, side);
        if (pen.has(px, pz) && pen.isAir(px, y + up, pz))
            pen.set(px, y + up, pz, state);
    }

    private BlockState lying(boolean alongOut) {
        return LOG.setValue(RotatedPillarBlock.AXIS, (alongOut ? to : to.getClockWise()).getAxis());
    }

    private void draw(int from, int end) {
        BlockState rail = Blocks.RAIL.defaultBlockState()
            .setValue(RailBlock.SHAPE, to.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
        for (int out = from; out <= end; out++)
            for (int side = -HALF; side <= HALF; side++) {
                if (Math.abs(side) < HALF && Place.hash(out, 0, side, seed) < 0.1)
                    continue;
                put(out, 0, side, Math.abs(side) == HALF ? lying(true) : DepthsBlocks.PLUMBWOOD_PLANKS.defaultBlockState());
                if (side == 0 && out < end - 3)
                    put(out, 1, 0, rail);
            }
        for (int side = -HALF; side <= HALF; side += 2 * HALF) {
            for (int up = 1; up < CRANE; up++)
                put(end - 1, up, side, LOG);
            for (int i = 1; i < 6; i++)
                put(end - 1 - i, -i, side, LOG);
            put(end - 1, CRANE + 1, side, LAMP);
        }
        for (int side = -HALF; side <= HALF; side++)
            put(end - 1, CRANE, side, lying(false));
        for (int out = end - 4; out <= end + 4; out++)
            put(out, CRANE + (out == end - 1 ? 1 : 0), 0, lying(true));
        int down = 9 + (int) (Place.hash(0, 1, 0, seed) * 10);
        for (int i = 1; i < down; i++)
            put(end + 4, CRANE - i, 0, LINE);
        bucket(end + 4, CRANE - down - 2);
        put(end - 3, 1, 0, LostMachines.RESONATOR.defaultBlockState().setValue(BlockStateProperties.FACING, to.getOpposite()));
        put(end - 2, 1, 0, AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, to.getAxis()));
        put(end - 1, 1, 0, AllBlocks.LARGE_COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, to.getAxis()));
        put(end - 4, 0, 1, DepthsBlocks.PLUMBWOOD_PLANKS.defaultBlockState());
        put(end - 4, 1, 1, Blocks.BARREL.defaultBlockState());
        pen.fill(x(end - 4, 1), y + 1, z(end - 4, 1), Loot.DIGGING);
    }

    private void bucket(int out, int up) {
        for (int u = -1; u <= 1; u++)
            for (int v = -1; v <= 1; v++)
                for (int high = 0; high < 3; high++) {
                    boolean inside = u == 0 && v == 0 && high > 0;
                    put(out + u, up + high, v, inside ? DepthsBlocks.UMBRITE_BLOCK.defaultBlockState() : high == 2 ? DepthsBlocks.MOORING_IRON.defaultBlockState()
                        : Blocks.CUT_COPPER.weathering().exposed().defaultBlockState());
                }
    }
}
