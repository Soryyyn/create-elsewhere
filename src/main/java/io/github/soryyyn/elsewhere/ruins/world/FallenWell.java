package io.github.soryyyn.elsewhere.ruins.world;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** A round tower with a well in it, whose current goes up to a floating island. Drawn whole, then broken ({@link Blueprint}). */
final class FallenWell {
    /** How far from its middle there has to be ground, in blocks. */
    static final int FOOTING = 9;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** About how wide the pieces are that break off. */
    private static final int SHARD = 7;

    private FallenWell() {
    }

    /** The same for the same seed. */
    static Blueprint draw(long seed) {
        RandomSource random = RandomSource.create(seed);
        return draw(random).turned(Rotation.getRandom(random));
    }

    private static Blueprint draw(RandomSource random) {
        Blueprint plan = new Blueprint(random);
        int seed = random.nextInt();
        plan.clear(15, 14);
        plan.root(14, 14);
        floor(plan);
        wall(plan);
        plan.fallUp((x, z) -> 6 + 12 * RuinsNoise.smooth(Math.floorMod((int) (Mth.atan2(z, x) * 100), 628) / 85.0, 0, seed),
            0.35, SHARD);
        shaft(plan);
        stairs(plan);
        crown(plan, 34, seed);
        return plan;
    }

    /** Round, in three steps. */
    private static void floor(Blueprint plan) {
        for (int step = 0; step < 3; step++) {
            int y = step;
            double radius = 14.2 - 2.1 * step;
            plan.paint(-15, y, -15, 15, y, 15, (x, at, z) -> {
                double far = Math.hypot(x, z);
                if (far < radius)
                    return far > 6.4 && far < 7.4 ? spoke(x, z) ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState()
                        : RuinsBlocks.FALLSTONE.defaultBlockState() : plan.bricks();
                return y > 0 && far < radius + 1 ? RuinsBlocks.FALLSTONE_BRICK_SLAB.defaultBlockState() : null;
            });
        }
    }

    private static boolean spoke(int x, int z) {
        return x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
    }

    /** It has eight gates, and a round window over every other one. */
    private static void wall(Blueprint plan) {
        plan.paint(-15, 1, -15, 15, 16, 15, (x, y, z) -> {
            double far = Math.hypot(x, z);
            if (far < 12.1 || far >= 14.2)
                return null;
            double eighth = Mth.atan2(z, x) / Mth.TWO_PI * 8, aside = (eighth - Math.round(eighth)) * Mth.TWO_PI / 8 * 13;
            boolean windowed = Math.floorMod(Math.round(eighth), 2) == 0;
            if (Math.abs(Math.abs(aside) - 4.6) < 0.9 && far >= 12.9)
                return RuinsBlocks.FALLSTONE_PILLAR.defaultBlockState();
            if (far >= 13.4)
                return y == 1 || y == 8 || y == 16 ? plan.bricks() : null;
            if (Math.abs(aside) < 2.4 && y < 6.6 - aside * aside * 0.45 || windowed && Math.hypot(aside, y - 12) < 2.6)
                return null;
            return y == 8 || y == 16 ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState() : plan.bricks();
        });
    }

    private static void shaft(Blueprint plan) {
        plan.paint(-5, -11, -5, 5, 4, 5, (x, y, z) -> {
            double far = Math.hypot(x, z);
            boolean entrance = Math.min(Math.abs(x), Math.abs(z)) < 1.5;
            if (far < 3.4)
                return y == -11 ? RuinsBlocks.FALLSTONE.defaultBlockState() : AIR;
            if (far >= 4.6 || y > 2 && entrance)
                return null;
            return y == 4 || y < 0 && Math.floorMod(y, 4) == 1 ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState()
                : plan.bricks();
        });
        plan.set(0, -10, 0, RuinsBlocks.UPWELL);
    }

    /** What is left of a stair that went up round the current. */
    private static void stairs(Blueprint plan) {
        RandomSource random = plan.random;
        for (int step = 0; step < 30; step++) {
            double turn = step * 0.36;
            int x = (int) Math.round(Math.cos(turn) * 9), z = (int) Math.round(Math.sin(turn) * 9), y = 4 + step;
            if (random.nextInt(4) > 0)
                plan.paint(x, y, z, x + 1, y, z + 1, (px, py, pz) -> random.nextInt(8) == 0 ? null
                    : RuinsBlocks.FALLSTONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
    }

    /** A ring that floats round the current, with what there is to find. */
    private static void crown(Blueprint plan, int floor, int seed) {
        plan.paint(-9, floor - 4, -9, 9, floor, 9, (x, y, z) -> {
            double far = Math.hypot(x, z);
            int down = floor - y;
            if (far < 2.6 + down * 0.5 || far > 8 - down * 1.1 + RuinsNoise.hash(x, z, seed) * 0.8)
                return null;
            return down == 0 && Math.abs(far - 5.2) < 0.6 ? RuinsBlocks.FALLSTONE.defaultBlockState() : plan.bricks();
        });
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX() * 6, z = side.getStepZ() * 6;
            if (side == Direction.EAST) {
                plan.set(x, floor + 1, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side.getOpposite()));
                continue;
            }
            for (int y = 2 + plan.random.nextInt(4); y > 0; y--)
                plan.set(x, floor + y, z, RuinsBlocks.FALLSTONE_PILLAR);
        }
    }
}
