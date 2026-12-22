package io.github.soryyyn.elsewhere.depths.world;

import com.zurrtum.create.AllBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A machine that somebody built round a great chain and left: a platform with lamps, and a wheel as high as a house. Stone fell
 * on one side of it, bucket by bucket, and Gravity Inverters made it rise again on the other.
 */
final class LostRig {
    private static final int FLOOR = 10, WHEEL_AT = 13, WHEEL = 7, HIGH = 10;
    private static final BlockState BRICKS = DepthsBlocks.DRIFTSTONE_BRICKS.defaultBlockState();
    private static final BlockState COPPER = Blocks.CUT_COPPER.weathering().exposed().defaultBlockState();
    private static final BlockState POST = DepthsBlocks.PLUMBWOOD_LOG.defaultBlockState();
    private static final BlockState IRON = DepthsBlocks.MOORING_IRON.defaultBlockState();
    private static final BlockState LAMP = DepthsBlocks.UMBRITE_LAMP.defaultBlockState();
    private static final BlockState LINE = Blocks.IRON_CHAIN.defaultBlockState();

    private final Pen pen;
    private final RandomSource random;
    private final int x, y, z;
    private final Direction to;

    private LostRig(Pen pen, RandomSource random, int x, int y, int z) {
        this.pen = pen;
        this.random = random;
        this.x = x;
        this.y = y;
        this.z = z;
        to = Direction.from2DDataValue(random.nextInt(4));
    }

    static void draw(Pen pen, RandomSource random, int x, int y, int z) {
        LostRig rig = new LostRig(pen, random, x, y, z);
        rig.wheel();
        rig.buckets(WHEEL_AT + WHEEL, 44 + random.nextInt(24));
        rig.buckets(WHEEL_AT - WHEEL, 12 + random.nextInt(20));
        rig.platform();
        rig.frame();
    }

    /** @param out towards the wheel, @param side along its axle */
    private void put(int out, int up, int side, BlockState state) {
        pen.add(x + to.getStepX() * out - to.getStepZ() * side, y + up, z + to.getStepZ() * out + to.getStepX() * side, state);
    }

    private boolean gone(int out, int up, int side, double share) {
        return Place.smooth(out / 3.1, (up + y) / 3.1, side / 3.1, pen.seed + x * 31 + z) > 1 - share;
    }

    private BlockState along(BlockState pillar, boolean axle) {
        Direction.Axis axis = axle ? to.getClockWise().getAxis() : to.getAxis();
        return pillar.setValue(RotatedPillarBlock.AXIS, axis);
    }

    private void wheel() {
        int middle = HIGH / 2;
        for (int u = -WHEEL - 2; u <= WHEEL + 2; u++)
            for (int v = -WHEEL - 2; v <= WHEEL + 2; v++) {
                double far = Math.hypot(u, v), tooth = (Math.atan2(v, u) / Mth.TWO_PI + 1) * 14 % 1;
                boolean rim = far > WHEEL - 1.6 && far < WHEEL + 0.4, cog = far >= WHEEL + 0.4 && far < WHEEL + 1.7 && tooth < 0.5;
                boolean spoke = far < WHEEL - 1 && (Math.abs(u) < 1 || Math.abs(v) < 1 || far < 2.3);
                for (int side = 0; side < 2; side++)
                    if ((rim || cog || spoke) && !(far > 3 && gone(u, v, 0, 0.2)))
                        put(WHEEL_AT + u, middle + v, side, rim ? COPPER : cog ? IRON : POST);
            }
        BlockState axle = along(AllBlocks.SHAFT.defaultBlockState(), true);
        for (int side = -5; side <= 6; side++)
            put(WHEEL_AT, middle, side, axle);
        for (int side : new int[] {-3, 4}) {
            put(WHEEL_AT, middle, side, along(AllBlocks.LARGE_COGWHEEL.defaultBlockState(), true));
            for (int up = -2; up < middle; up++)
                put(WHEEL_AT, up, side > 0 ? side + 1 : side - 1, POST);
        }
    }

    /** Buckets on two lines, as far down as they are still whole. On the side that rose, the Gravity Inverters hang on them still. */
    private void buckets(int out, int length) {
        boolean rose = out < WHEEL_AT;
        for (int down = 0; down < length; down++) {
            int up = HIGH / 2 - down;
            for (int side = -1; side <= 2; side += 3)
                if (rose || down < length - random.nextInt(5))
                    put(out, up, side, LINE);
            if (rose && down == length - 1)
                for (int side = 0; side < 2; side++)
                    put(out, up, side, LostMachines.GRAVITY_INVERTER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            if (down > length - 5 || down % 7 != 3 || random.nextInt(5) == 0)
                continue;
            boolean full = random.nextInt(4) == 0;
            for (int u = -1; u <= 1; u++)
                for (int side = 0; side < 2; side++)
                    for (int v = 0; v < 3; v++) {
                        boolean inside = u == 0 && v > 0;
                        if (!inside)
                            put(out + u, up + v, side, v == 2 ? IRON : COPPER);
                        else if (full && v == 1)
                            put(out, up + v, side, DepthsBlocks.UMBRITE_BLOCK.defaultBlockState());
                    }
        }
    }

    private void platform() {
        for (int u = -FLOOR; u <= WHEEL_AT + 2; u++)
            for (int side = -FLOOR; side <= FLOOR; side++) {
                double far = Math.hypot(u, side);
                boolean jetty = u > 5 && (side >= -6 && side <= -3 || side >= 4 && side <= 7);
                boolean edge = far > FLOOR - 1.2 && far <= FLOOR + 0.3;
                if (far > FLOOR + 0.3 && !jetty || far < 5 || gone(u, 0, side, 0.3))
                    continue;
                put(u, -1, side, edge || jetty ? COPPER : BRICKS);
                if (far < FLOOR - 2)
                    put(u, -2, side, BRICKS);
                if (edge && random.nextInt(5) > 1)
                    put(u, 0, side, Blocks.IRON_BARS.defaultBlockState());
            }
        for (int ring = 0; ring < 4; ring++)
            for (double angle = 0; angle < Mth.TWO_PI; angle += Mth.TWO_PI / 8) {
                int u = (int) Math.round(Math.cos(angle) * (8 - ring)), side = (int) Math.round(Math.sin(angle) * (8 - ring));
                put(u, -3 - ring, side, IRON);
            }
    }

    private void frame() {
        for (int post = 0; post < 8; post++) {
            double angle = (post + 0.5) * Mth.TWO_PI / 8;
            int u = (int) Math.round(Math.cos(angle) * (FLOOR - 1.5)), side = (int) Math.round(Math.sin(angle) * (FLOOR - 1.5));
            boolean broken = random.nextInt(4) == 0;
            int high = broken ? 2 + random.nextInt(5) : HIGH;
            for (int up = 0; up < high; up++)
                put(u, up, side, POST);
            if (broken || post % 3 == 0)
                put(u, broken ? high : -2, side, LAMP);
        }
        for (int u = -FLOOR; u <= FLOOR; u++)
            for (int side = -FLOOR; side <= FLOOR; side++) {
                double far = Math.hypot(u, side);
                boolean beam = (u == 0 || side == 0) && far > 3;
                if (far > FLOOR + 0.3 || far < FLOOR - 2.4 && !beam || gone(u, HIGH, side, 0.32))
                    continue;
                put(u, HIGH, side, beam ? IRON : COPPER);
                if (far > FLOOR - 2.4 && far < FLOOR - 1 && Math.floorMod(u * 5 + side * 3, 6) == 0)
                    lamp(u, HIGH - 1, side, 1 + random.nextInt(3));
                if (far > FLOOR - 1.4 && random.nextInt(3) > 0)
                    put(u, HIGH + 1, side, BRICKS);
            }
        lamp(-6, -3, 3, 5 + random.nextInt(6));
        lamp(3, -4, -6, 9 + random.nextInt(8));
        put(-7, 0, 0, AllBlocks.ANDESITE_CASING.defaultBlockState());
        put(-7, 1, 0, AllBlocks.LARGE_COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        put(-6, 0, 2, AllBlocks.ANDESITE_CASING.defaultBlockState());
        put(-7, -1, 3, BRICKS);
        put(-7, 0, 3, Blocks.BARREL.defaultBlockState());
        pen.fill(x - to.getStepX() * 7 - to.getStepZ() * 3, y, z - to.getStepZ() * 7 + to.getStepX() * 3, Loot.LOST_RIG);
    }

    private void lamp(int out, int up, int side, int line) {
        for (int i = 0; i < line; i++)
            put(out, up - i, side, LINE);
        put(out, up - line, side, LAMP);
    }
}
