package io.github.soryyyn.elsewhere.end.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.end.EndLand;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * A tree: a trunk of stone under a crown of leaves with lights in it. In the Ruins the top of the crown comes apart and rises,
 * in the Spires it ends in a point like a drop that falls up, in the Steps it is flat, with a smaller one on a branch.
 */
public class BlossomFeature extends DrawnFeature {
    public static final MapCodec<BlossomFeature> CODEC = MapCodec.unit(BlossomFeature::new);
    /** How much of a crown is lights. */
    private static final double LIGHTS = 0.07;

    public BlossomFeature() {
        super(3);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    void draw(Blueprint plan, EndLand land) {
        int high = 5 + plan.random.nextInt(4);
        switch (land) {
            case RUINS -> risingCrown(plan, high);
            case SPIRES -> dropCrown(plan, high);
            case STEPS -> flatCrowns(plan, high);
        }
        plan.paint(0, 1, 0, 0, high, 0, (x, y, z) -> plan.set.pillar().defaultBlockState());
        plan.rootColumn(0, 0, 3);
    }

    private static void risingCrown(Blueprint plan, int middle) {
        RandomSource random = plan.random;
        double radius = 2.4 + random.nextDouble() * 1.1;
        int seed = random.nextInt();
        ball(plan, 0, middle, 0, radius, seed);
        int y = middle + (int) radius;
        for (double clump = 1.5; clump > 0.2; clump -= 0.35) {
            y += 2 + random.nextInt(2);
            ball(plan, random.nextInt(5) - 2, y, random.nextInt(5) - 2, clump, seed);
        }
    }

    private static void dropCrown(Blueprint plan, int trunk) {
        double radius = 2 + plan.random.nextDouble();
        int high = 6 + (int) (radius * 1.5), seed = plan.random.nextInt();
        layer(plan, 0, trunk - 3, 0, radius - 0.9, seed);
        for (int y = 0; y < high; y++)
            layer(plan, 0, trunk - 2 + y, 0, radius * Math.pow(1 - (double) y / high, 0.75), seed);
    }

    private static void flatCrowns(Blueprint plan, int top) {
        RandomSource random = plan.random;
        int seed = random.nextInt(), reach = 2 + random.nextInt(2), branch = top - 3;
        umbrella(plan, 0, top, 3 + random.nextDouble() * 1.2, seed);
        BlockState wood = plan.set.pillar().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        plan.paint(1, branch, 0, reach, branch, 0, (x, y, z) -> wood);
        umbrella(plan, reach + 1, branch, 1.6 + random.nextDouble() * 0.6, seed + 1);
    }

    private static void umbrella(Blueprint plan, int x, int top, double radius, int seed) {
        layer(plan, x, top, 0, radius, seed);
        layer(plan, x, top + 1, 0, radius - 1.3, seed);
    }

    private static void ball(Blueprint plan, int x, int y, int z, double radius, int seed) {
        int out = Mth.ceil(radius);
        for (int dy = -out; dy <= out; dy++)
            if (Math.abs(dy) <= radius)
                layer(plan, x, y + dy, z, Math.sqrt(radius * radius - dy * dy), seed);
    }

    /** One layer of leaves, ragged at its edge. */
    private static void layer(Blueprint plan, int midX, int y, int midZ, double radius, int seed) {
        int out = Mth.ceil(radius + 1);
        BlockState leaves = plan.set.leaves().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        plan.paint(midX - out, y, midZ - out, midX + out, y, midZ + out, (x, py, z) -> {
            if (Math.hypot(x - midX, z - midZ) > radius + PlaceNoise.hash(x, z, seed + y) * 0.6)
                return null;
            return PlaceNoise.hash(x, z, seed - y) < LIGHTS ? plan.set.bloom().defaultBlockState() : leaves;
        });
    }
}
