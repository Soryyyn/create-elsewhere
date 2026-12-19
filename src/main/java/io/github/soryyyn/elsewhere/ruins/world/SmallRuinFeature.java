package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** What is left of smaller buildings: pillars, walls, arches, stones with glyphs, cogwheels, floors and stairs. */
public class SmallRuinFeature implements Feature {
    public static final MapCodec<SmallRuinFeature> CODEC = MapCodec.unit(SmallRuinFeature::new);

    private static final List<Consumer<Blueprint>> KINDS = List.of(SmallRuinFeature::pillars, SmallRuinFeature::pillars,
        SmallRuinFeature::wall, SmallRuinFeature::wall, SmallRuinFeature::arch, SmallRuinFeature::arch,
        SmallRuinFeature::glyphStones, SmallRuinFeature::cog, SmallRuinFeature::floor, SmallRuinFeature::stairs);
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
        if (!level.getBlockState(ground).is(RuinsBlocks.FLICKER_GROWS_ON) || RuinStructure.isNear(level, ground, 3))
            return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int high = level.getHeight(Heightmap.Types.WORLD_SURFACE, ground.relative(side, 4)) - 1;
            if (Math.abs(high - ground.getY()) > UNEVEN)
                return false;
        }
        Blueprint plan = new Blueprint(random);
        KINDS.get(random.nextInt(KINDS.size())).accept(plan);
        put(level, random, ground, plan);
        return true;
    }

    /** An arch or a circle of stones, which have room on it. */
    static void onIslet(WorldGenLevel level, RandomSource random, BlockPos top) {
        Blueprint plan = new Blueprint(random);
        if (random.nextBoolean())
            arch(plan);
        else
            glyphStones(plan);
        put(level, random, top, plan);
    }

    private static void put(WorldGenLevel level, RandomSource random, BlockPos ground, Blueprint plan) {
        plan.turned(Rotation.getRandom(random)).build(level, ground,
            new BoundingBox(ground).inflatedBy(REACH, 64, REACH), (pos, state) -> {
            });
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
            for (int drum = random.nextInt(4); drum > 0; drum--) {
                y += 1 + random.nextInt(2);
                x += random.nextInt(5) / 4;
                for (int high = 1 + random.nextInt(2); high > 0; high--)
                    plan.set(x, y++, z, RuinsBlocks.FALLSTONE_PILLAR);
            }
            plan.rubble(x, y + 1, z);
        }
    }

    private static void wall(Blueprint plan) {
        RandomSource random = plan.random;
        int half = 4 + random.nextInt(4), high = 6 + random.nextInt(4), break0 = 2 + random.nextInt(3);
        double slope = (random.nextDouble() - 0.5) * 0.9;
        plan.paint(-half, 1, 0, half, high, 1, (x, y, z) -> {
            double aside = Math.abs(Math.floorMod(x + half, 5) - 2);
            boolean window = y >= 2 && aside < 1.5 && y < 5.5 - aside * aside;
            if (window)
                return z == 0 && y < 4 && random.nextInt(3) == 0 ? RuinsBlocks.VOIDGLASS.defaultBlockState() : null;
            if (z == 1)
                return aside == 2 ? RuinsBlocks.FALLSTONE_PILLAR.defaultBlockState() : null;
            return y == high || y == 1 ? RuinsBlocks.FALLSTONE.defaultBlockState() : plan.bricks();
        });
        for (int x = -half; x <= half; x++)
            plan.rootColumn(x, 0, 4);
        plan.fallUp((x, z) -> break0 + 1.5 + slope * x, 0.15, SHARD);
    }

    /** Both its legs stand; the stones between them hang in the air. */
    private static void arch(Blueprint plan) {
        RandomSource random = plan.random;
        int half = 3 + random.nextInt(4), legs = 3 + random.nextInt(4);
        int deep = random.nextInt(2);
        plan.paint(-half - 1, 1, 0, half + 1, legs + half + 2, deep, (x, y, z) -> {
            double far = Math.hypot(x, Math.max(0, y - legs));
            return far > half - 0.6 && far < half + 1.4 ? y == legs ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState()
                : plan.bricks() : null;
        });
        for (int z = 0; z <= deep; z++) {
            plan.rootColumn(half, z, 5);
            plan.rootColumn(-half, z, 5);
        }
        plan.fallUp((x, z) -> legs + (random.nextBoolean() ? 1 : 0), 0.12, SHARD);
    }

    private static void glyphStones(Blueprint plan) {
        RandomSource random = plan.random;
        int count = 1 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            double turn = (i + random.nextDouble() * 0.5) / count * Mth.TWO_PI;
            int x = (int) Math.round(Math.cos(turn) * 4), z = (int) Math.round(Math.sin(turn) * 4);
            int high = 3 + random.nextInt(5), wide = random.nextInt(2);
            plan.paint(x, 1, z, x + wide, high, z, (px, y, pz) -> (y > 1 && random.nextInt(5) > 1
                ? RuinsBlocks.GLYPH_FALLSTONE : RuinsBlocks.FALLSTONE).defaultBlockState());
            for (int px = x; px <= x + wide; px++)
                plan.rootColumn(px, z, 5);
            plan.set(x, high + 2 + random.nextInt(2), z, RuinsBlocks.GLYPH_FALLSTONE);
        }
    }

    private static void cog(Blueprint plan) {
        RandomSource random = plan.random;
        int radius = 4 + random.nextInt(3);
        BigRuin.wheel(plan, radius, 1, random.nextInt(3), random.nextDouble() * 1.4);
        int stands = 1 + random.nextInt(radius);
        plan.fallUp((x, z) -> stands + x * 0.4, 0.3, SHARD);
    }

    /** A floor of tiles with a post on each corner, and pieces of it in the air. */
    private static void floor(Blueprint plan) {
        RandomSource random = plan.random;
        int half = 3 + random.nextInt(3);
        plan.paint(-half, 0, -half, half, 0, half, (x, y, z) -> random.nextInt(half * half) < x * x / 2 ? null : plan.tiles());
        for (int x = -half; x <= half; x += 2 * half)
            for (int z = -half; z <= half; z += 2 * half)
                for (int y = 1 + random.nextInt(4); y > 0; y--)
                    plan.set(x, y, z, RuinsBlocks.FALLSTONE_BRICK_WALL);
        for (int i = 2 + random.nextInt(3); i > 0; i--)
            plan.rubble(random.nextInt(2 * half + 1) - half, 2 + random.nextInt(9), random.nextInt(2 * half + 1) - half);
    }

    /** Stairs that go up to nothing. */
    private static void stairs(Blueprint plan) {
        RandomSource random = plan.random;
        int high = 5 + random.nextInt(5);
        for (int step = 0; step < high; step++)
            for (int x = -1; x <= 1; x++) {
                plan.set(x, step + 1, step - high / 2, RuinsBlocks.FALLSTONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.SOUTH));
                for (int y = step; y > Math.max(0, step - 3); y--)
                    plan.set(x, y, step - high / 2, plan.bricks());
                if (step < 4)
                    plan.rootColumn(x, step - high / 2, 3);
            }
        int stands = 3 + random.nextInt(3);
        plan.fallUp((x, z) -> stands, 0.35, SHARD);
    }
}
