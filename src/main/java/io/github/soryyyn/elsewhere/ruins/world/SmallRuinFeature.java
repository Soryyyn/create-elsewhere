package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** What is left of smaller buildings: a broken wall, or a row of broken pillars. */
public class SmallRuinFeature implements Feature {
    public static final MapCodec<SmallRuinFeature> CODEC = MapCodec.unit(SmallRuinFeature::new);

    /** A feature may reach this far from the chunk it is placed in. */
    private static final int REACH = 15;
    private static final int UNEVEN = 4;
    /** About how wide the pieces are that break off. */
    private static final int SHARD = 4;

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, origin).below();
        if (!level.getBlockState(ground).is(RuinsBlocks.FLICKER_GROWS_ON) || FallenWellStructure.isNear(level, ground, 3))
            return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int high = level.getHeight(Heightmap.Types.WORLD_SURFACE, ground.relative(side, 4)) - 1;
            if (Math.abs(high - ground.getY()) > UNEVEN)
                return false;
        }
        Blueprint plan = new Blueprint(random);
        if (random.nextBoolean())
            wall(plan);
        else
            pillars(plan);
        BoundingBox reach = new BoundingBox(ground).inflatedBy(REACH, 64, REACH);
        plan.turned(Rotation.getRandom(random)).build(level, ground, reach, (pos, state) -> {
        });
        Overgrowth.grow(level, random, ground, 3, 8, reach);
        return true;
    }

    /** Two to five in a row: each broken somewhere, its drums rising off it. */
    private static void pillars(Blueprint plan) {
        RandomSource random = plan.random;
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            int x = (i - count / 2) * 4, z = random.nextInt(3) - 1, stands = 2 + random.nextInt(8);
            plan.rootColumn(x, z, 5);
            plan.set(x, 1, z, RuinsBlocks.CHISELED_FALLSTONE);
            for (int y = 2; y <= stands; y++)
                plan.set(x, y, z, RuinsBlocks.FALLSTONE_PILLAR);
            int y = stands + 1;
            for (int drum = random.nextInt(3); drum > 0; drum--) {
                y += 1 + random.nextInt(2);
                for (int high = 1 + random.nextInt(2); high > 0; high--)
                    plan.set(x, y++, z, RuinsBlocks.FALLSTONE_PILLAR);
            }
        }
    }

    private static void wall(Blueprint plan) {
        RandomSource random = plan.random;
        int half = 4 + random.nextInt(4), high = 6 + random.nextInt(4), stands = 2 + random.nextInt(3);
        double slope = (random.nextDouble() - 0.5) * 0.9;
        plan.paint(-half, 1, 0, half, high, 1, (x, y, z) -> {
            double aside = Math.abs(Math.floorMod(x + half, 5) - 2);
            if (y >= 2 && aside < 1.5 && y < 5.5 - aside * aside)
                return null;
            if (z == 1)
                return aside == 2 ? RuinsBlocks.FALLSTONE_PILLAR.defaultBlockState() : null;
            return y == high || y == 1 ? RuinsBlocks.FALLSTONE.defaultBlockState() : plan.bricks();
        });
        for (int x = -half; x <= half; x++)
            plan.rootColumn(x, 0, 4);
        plan.fallUp((x, z) -> stands + 1.5 + slope * x, 0.15, SHARD);
    }
}
