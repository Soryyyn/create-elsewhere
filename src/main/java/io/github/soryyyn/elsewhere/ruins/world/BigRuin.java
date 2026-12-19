package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.Codec;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import io.github.soryyyn.elsewhere.ruins.Accent;
import io.github.soryyyn.elsewhere.ruins.RuinsNoise;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The big ruins of the Ruins, each drawn whole and then broken ({@link Blueprint}). */
public enum BigRuin implements StringRepresentable {
    /** A well whose current goes up into a hole in the sky, past a floating ring. */
    WELL("well", BigRuin::well, 9, Accent.CYAN),
    /** A stepped temple with a window to the stars in a huge frame. */
    STAR_GATE("star_gate", BigRuin::starGate, 8, Accent.RED),
    /** An aqueduct for Gloam: its channel is upside down. */
    AQUEDUCT("aqueduct", BigRuin::aqueduct, 12, Accent.VIOLET),
    /** A cogwheel, half buried. */
    COG("cog", BigRuin::cog, 8, Accent.LIME);

    public static final Codec<BigRuin> CODEC = StringRepresentable.fromEnum(BigRuin::values);
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** About how wide the pieces are that break off. */
    private static final int SHARD = 7;

    private final String name;
    private final Function<RandomSource, Blueprint> plan;
    /** How far from its middle there has to be ground, in blocks. */
    final int footing;
    final Accent accent;

    BigRuin(String name, Function<RandomSource, Blueprint> plan, int footing, Accent accent) {
        this.name = name;
        this.plan = plan;
        this.footing = footing;
        this.accent = accent;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The same for the same seed. */
    Blueprint draw(long seed) {
        RandomSource random = RandomSource.create(seed);
        return plan.apply(random).turned(Rotation.getRandom(random));
    }

    /** Stone with a line of light along an axis. */
    private static BlockState seam(Accent accent, Direction.Axis axis) {
        return RuinsBlocks.SEAMLIT_FALLSTONE.get(accent).defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static Blueprint well(RandomSource random) {
        Blueprint plan = new Blueprint(random);
        int seed = random.nextInt();
        plan.clear(15, 14);
        plan.root(14, 14);
        // a round floor in three steps
        for (int step = 0; step < 3; step++) {
            int y = step;
            double radius = 14.2 - 2.1 * step;
            plan.paint(-15, y, -15, 15, y, 15, (x, at, z) -> {
                double far = Math.hypot(x, z);
                if (far < radius)
                    return far > 6.4 && far < 7.4 ? spoke(x, z) ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState()
                        : RuinsBlocks.FALLSTONE.defaultBlockState() : plan.tiles();
                return y > 0 && far < radius + 1 ? RuinsBlocks.FALLSTONE_TILE_SLAB.defaultBlockState() : null;
            });
        }
        // the wall round it: eight gates, a window of stars over every other one
        plan.paint(-15, 1, -15, 15, 16, 15, (x, y, z) -> {
            double far = Math.hypot(x, z);
            if (far < 12.1 || far >= 14.2)
                return null;
            double eighth = Mth.atan2(z, x) / Mth.TWO_PI * 8, aside = (eighth - Math.round(eighth)) * Mth.TWO_PI / 8 * 13;
            boolean windowed = Math.floorMod(Math.round(eighth), 2) == 0;
            if (Math.abs(Math.abs(aside) - 4.6) < 0.9 && far >= 12.9)
                return Math.abs(Math.abs(aside) - 4.6) < 0.5 ? seam(Accent.CYAN, Direction.Axis.Y)
                    : RuinsBlocks.FALLSTONE_PILLAR.defaultBlockState();
            if (far >= 13.4)
                return y == 1 || y == 8 || y == 16 ? plan.bricks() : null;
            if (Math.abs(aside) < 2.4 && y < 6.6 - aside * aside * 0.45)
                return null;
            if (windowed && Math.hypot(aside, y - 12) < 2.6)
                return RuinsBlocks.VOIDGLASS.defaultBlockState();
            return y == 16 ? seam(Accent.CYAN, Math.abs(x) > Math.abs(z) ? Direction.Axis.Z : Direction.Axis.X)
                : y == 8 ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState() : plan.bricks();
        });
        plan.fallUp((x, z) -> 6 + 12 * RuinsNoise.smooth(Math.floorMod((int) (Mth.atan2(z, x) * 100), 628) / 85.0, 0, seed),
            0.35, SHARD);
        // the shaft, with bands of stars, and its rim
        plan.paint(-5, -11, -5, 5, 4, 5, (x, y, z) -> {
            double far = Math.hypot(x, z);
            boolean entrance = Math.min(Math.abs(x), Math.abs(z)) < 1.5;
            if (far < 3.4)
                return y == -11 ? RuinsBlocks.VOIDGLASS.defaultBlockState() : AIR;
            if (far >= 4.6 || y > 2 && entrance)
                return null;
            if (y == 4)
                return random.nextInt(3) == 0 ? RuinsBlocks.FRAYING_FALLSTONE_BRICKS.defaultBlockState()
                    : RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState();
            return y < 0 && Math.floorMod(y, 4) == 1 ? RuinsBlocks.VOIDGLASS.defaultBlockState() : plan.bricks();
        });
        plan.set(0, -10, 0, RuinsBlocks.UPWELL);
        // steps that went up round it
        for (int step = 0; step < 30; step++) {
            double turn = step * 0.36;
            int x = (int) Math.round(Math.cos(turn) * 9), z = (int) Math.round(Math.sin(turn) * 9), y = 4 + step;
            if (random.nextInt(4) == 0)
                plan.rubble(x, y, z);
            else
                plan.paint(x, y, z, x + 1, y, z + 1, (px, py, pz) -> random.nextInt(8) == 0 ? null
                    : RuinsBlocks.FALLSTONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        crown(plan, 34, seed);
        return plan;
    }

    private static boolean spoke(int x, int z) {
        return x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
    }

    /** A ring that floats round the current, with what there is to find. */
    private static void crown(Blueprint plan, int floor, int seed) {
        RandomSource random = plan.random;
        plan.paint(-9, floor - 4, -9, 9, floor, 9, (x, y, z) -> {
            double far = Math.hypot(x, z);
            int down = floor - y;
            if (far < 2.6 + down * 0.5 || far > 8 - down * 1.1 + RuinsNoise.hash(x, z, seed) * 0.8)
                return null;
            if (down == 0)
                return Math.abs(far - 5.2) < 0.6 ? RuinsBlocks.FALLSTONE.defaultBlockState() : plan.tiles();
            return plan.bricks();
        });
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX() * 6, z = side.getStepZ() * 6;
            if (side == Direction.EAST) {
                plan.set(x, floor + 1, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side.getOpposite()));
                continue;
            }
            int high = 2 + random.nextInt(4);
            for (int y = 1; y <= high; y++)
                plan.set(x, floor + y, z, y == 2 ? RuinsBlocks.GLYPH_FALLSTONE : RuinsBlocks.FALLSTONE_PILLAR);
            plan.rubble(x, floor + high + 2, z);
        }
        for (int i = 0; i < 6; i++) {
            double turn = random.nextDouble() * Mth.TWO_PI, far = 7 + random.nextDouble() * 6;
            plan.rubble((int) (Math.cos(turn) * far), floor + random.nextInt(14) - 8, (int) (Math.sin(turn) * far));
        }
    }

    private static Blueprint starGate(RandomSource random) {
        Blueprint plan = new Blueprint(random);
        int seed = random.nextInt();
        plan.clear(16, 12);
        plan.root(16, 12);
        for (int step = 0; step < 4; step++) {
            int wide = 13 - step, deep = 9 - step * 2 + (step > 1 ? 1 : 0);
            plan.paint(-wide, step, -deep, wide, step, deep, (x, y, z) ->
                y < 3 && Math.abs(x) <= 2 && z == deep && y > 0 ? stairs(Direction.NORTH)
                    : Math.abs(x) == wide && Math.abs(z) == deep ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState()
                    : Math.max(Math.abs(x) - wide, Math.abs(z) - deep) == 0 ? plan.bricks() : plan.tiles());
        }
        frame(plan, 0, 0, 4, 27, 10, 7, 2);
        // it steps in towards the top
        for (int up = 0; up < 4; up++) {
            int wide = 11 - up * 3;
            plan.paint(-wide, 28 + up, -2, wide, 28 + up, 2, (x, y, z) -> Math.abs(x) == wide || x == 0
                ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState() : plan.bricks());
        }
        frame(plan, -17, 3, 0, 12, 4, 3, 1);
        frame(plan, 17, 3, 0, 15, 4, 3, 1);
        int lean = random.nextBoolean() ? 1 : -1;
        plan.fallUp((x, z) -> Math.abs(x) > 12 ? 7 + 5 * RuinsNoise.smooth(x / 3.0, z / 3.0, seed)
            : 17 + lean * x * 0.75 + 5 * RuinsNoise.smooth(x / 3.0, 7, seed), 0.25, SHARD);
        chamber(plan);
        return plan;
    }

    /** A wall with a six-sided window of stars in it, its rim full of glyphs. */
    private static void frame(Blueprint plan, int midX, int midZ, int bottom, int top, int halfWide, int window, int thick) {
        double middle = (bottom + top) / 2.0, tall = (top - bottom) / 2.0 - 1;
        plan.paint(midX - halfWide, bottom, midZ - thick, midX + halfWide, top, midZ + thick, (x, y, z) -> {
            int across = Math.abs(x - midX), out = Math.abs(z - midZ);
            double half = Math.min(window, (tall - Math.abs(y - middle)) * 1.5);
            if (across <= half)
                return out == 0 ? RuinsBlocks.VOIDGLASS.defaultBlockState() : null;
            if (across == halfWide)
                return RuinsBlocks.FALLSTONE_PILLAR.defaultBlockState();
            if (out == thick && across < halfWide - 1)
                return null;
            if (across <= half + 1)
                return seam(Accent.RED, Math.abs(y - middle) < tall - window / 1.5 ? Direction.Axis.Y : Direction.Axis.X);
            if (across <= half + 2.5)
                return (Math.floorMod(x + y, 3) == 0 ? RuinsBlocks.GLYPH_FALLSTONE : RuinsBlocks.FALLSTONE).defaultBlockState();
            return plan.bricks();
        });
        for (int x = midX - halfWide; x <= midX + halfWide; x++)
            for (int z = midZ - thick; z <= midZ + thick; z++)
                plan.rootColumn(x, z, 6);
    }

    /** Below the temple, down a flight of steps at its back. */
    private static void chamber(Blueprint plan) {
        plan.paint(-6, -7, -5, 6, -1, 5, (x, y, z) -> {
            boolean wall = Math.abs(x) == 6 || Math.abs(z) == 5;
            if (y == -7)
                return plan.tiles();
            if (y == -1)
                return Math.abs(x) < 3 && Math.abs(z) < 2 ? RuinsBlocks.VOIDGLASS.defaultBlockState() : plan.bricks();
            if (wall)
                return y == -4 && (x + z) % 2 == 0 ? RuinsBlocks.GLYPH_FALLSTONE.defaultBlockState() : plan.bricks();
            return Math.abs(x) == 4 && Math.abs(z) == 3 ? RuinsBlocks.FALLSTONE_PILLAR.defaultBlockState() : AIR;
        });
        for (int down = 0; down <= 6; down++) {
            int z = -11 + down, floor = -down;
            for (int x = -1; x <= 1; x++) {
                plan.set(x, floor, z, stairs(Direction.NORTH));
                for (int y = floor + 1; y <= (z < -5 ? 5 : floor + 3); y++)
                    plan.set(x, y, z, AIR);
                plan.set(x, floor - 1, z, plan.bricks());
            }
        }
        plan.set(0, -6, 3, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
    }

    private static BlockState stairs(Direction up) {
        return RuinsBlocks.FALLSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
    }

    private static Blueprint aqueduct(RandomSource random) {
        Blueprint plan = new Blueprint(random);
        int seed = random.nextInt();
        int span = 12, spans = 5, ceiling = 16, length = span * spans / 2;
        boolean[] stands = new boolean[spans];
        for (int i = 0; i < spans; i++)
            stands[i] = i == spans / 2 || random.nextInt(5) < 2;
        BlockState gloam = ElsewhereFluids.GLOAM.defaultFluidState().createLegacyBlock();
        plan.paint(-length, 1, -3, length, ceiling + 1, 3, (x, y, z) -> {
            int side = Math.abs(z), from = Math.floorMod(x + length, span);
            boolean pier = from <= 1 || from >= span - 1;
            double middle = Math.abs(from - span / 2.0) / (span / 2.0);
            if (y == ceiling + 1)
                return side == 3 && from % 2 == 0 ? RuinsBlocks.FALLSTONE_TILE_SLAB.defaultBlockState() : null;
            if (y == ceiling)
                return plan.tiles();
            if (side < 2)
                return null;
            if (pier)
                return side == 3 && y > 1 && y < ceiling - 1 && from == 0
                    ? seam(Accent.VIOLET, Direction.Axis.Y) : plan.bricks();
            if (y == ceiling - 1 && side == 3)
                return seam(Accent.VIOLET, Direction.Axis.X);
            return y >= ceiling - 2 - middle * middle * 5.5 ? plan.bricks() : null;
        });
        for (int x = -length; x <= length; x += span)
            for (int dx = -1; dx <= 1; dx++)
                for (int z = -3; z <= 3; z++)
                    if (Math.abs(z) > 1)
                        plan.rootColumn(x + dx, z, 14);
        plan.fallUp((x, z) -> {
            int at = Mth.clamp(Math.floorDiv(x + length, span), 0, spans - 1);
            return stands[at] ? 99 : 4 + 9 * RuinsNoise.smooth(x / 4.0, 3, seed);
        }, 0.2, SHARD);
        // Gloam hangs under the ceiling where that still holds, between a wall at each end
        for (int i = 0; i < spans; i++) {
            if (!stands[i])
                continue;
            int from = i * span - length, to = from + span;
            for (int x = from; x < to; x++)
                for (int z = -1; z <= 1; z++) {
                    boolean wall = x == from && (i == 0 || !stands[i - 1]) || x == to - 1 && (i == spans - 1 || !stands[i + 1]);
                    plan.set(x, ceiling, z, RuinsBlocks.FALLSTONE_TILES);
                    plan.set(x, ceiling - 1, z, wall ? RuinsBlocks.FALLSTONE_BRICKS.defaultBlockState() : gloam);
                    if (!wall)
                        for (int side = -2; side <= 2; side += 4)
                            plan.set(x, ceiling - 1, side, RuinsBlocks.FALLSTONE_BRICKS);
                }
        }
        return plan;
    }

    private static Blueprint cog(RandomSource random) {
        Blueprint plan = new Blueprint(random);
        int seed = random.nextInt();
        wheel(plan, 17, 1, 9, 0.1 + random.nextDouble() * 0.15);
        for (int x = -10; x <= 10; x++)
            plan.rootColumn(x, 0, 14);
        // most of it still stands, one side of it has come apart
        plan.fallUp((x, z) -> 25 - Math.max(0, x + 2) * 1.5 + 4 * RuinsNoise.smooth(x / 4.0 + 50, z / 4.0, seed), 0.25, SHARD);
        Blueprint small = new Blueprint(random);
        wheel(small, 8, 1, 1, 1.25 + random.nextDouble() * 0.2);
        small.fallUp((x, z) -> x > 1 ? 1 : 20, 0.4, SHARD - 2);
        plan.add(small, random.nextBoolean() ? 17 : -17, 0, 6);
        return plan;
    }

    /** A cogwheel that stands across z, leaning by an angle, its middle at a height. */
    static void wheel(Blueprint plan, int radius, int halfThick, int middle, double lean) {
        double sin = Math.sin(lean), cos = Math.cos(lean);
        int teeth = Math.max(8, radius * 3 / 4), reach = radius + 3;
        double deep = Math.max(1.2, radius * 0.16);
        plan.paint(-reach, middle - reach, -reach, reach, middle + reach, reach, (x, y, z) -> {
            double up = (y - middle) * cos - z * sin, across = (y - middle) * sin + z * cos;
            double far = Math.hypot(x, up), turn = Mth.atan2(up, x);
            boolean axle = far < Math.max(1.2, radius * 0.13);
            if (axle && Math.abs(across) <= halfThick + 3.5)
                return RuinsBlocks.FALLSTONE_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                    lean > 0.8 ? Direction.Axis.Y : Direction.Axis.Z);
            if (Math.abs(across) > halfThick + 0.5)
                return null;
            boolean tooth = Math.cos(turn * teeth) > -0.1;
            if (radius > 12 && Math.abs(far - radius * 0.76) < 0.6)
                return seam(Accent.LIME, Math.abs(x) > Math.abs(up) ? Direction.Axis.Y : Direction.Axis.X);
            if (far < radius * 0.28 || far > radius * 0.68 && far <= radius - deep + 1)
                return far < radius * 0.28 && Math.abs(across) > halfThick - 0.5
                    ? RuinsBlocks.CHISELED_FALLSTONE.defaultBlockState() : plan.bricks();
            if (far > radius - deep + 1 && far <= radius + 1.5)
                return tooth ? RuinsBlocks.FALLSTONE_TILES.defaultBlockState() : null;
            boolean spoke = Math.abs(Math.sin(turn * 3)) * far < radius * 0.22;
            return spoke && far < radius * 0.75 && Math.abs(across) <= halfThick - 0.4 ? plan.bricks() : null;
        });
    }
}
