package io.github.soryyyn.elsewhere.end;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * One piece of a Vestige ruin, built with some randomness: a broken pillar standing (1 to 4 tall), a pillar toppled
 * over and lying beside its stump, a toppled arch (two legs and the lintel lying flat) or a cracked floor of bricks
 * and slabs set into the ground. No rooms, no loot: real ruins come later. Every block sits on the ground of its own
 * column, so pieces follow the terrain, and none go on Gloam or over an edge.
 */
public record VestigeRuinFeature() implements Feature {
    public static final MapCodec<VestigeRuinFeature> CODEC = MapCodec.unit(VestigeRuinFeature::new);
    private static final int NO_GROUND = Integer.MIN_VALUE;

    @Override
    public MapCodec<VestigeRuinFeature> codec() {
        return CODEC;
    }

    /** {@code origin} is the first air above the ground. */
    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        if (ground(level, origin.getX(), origin.getZ(), origin.getY()) == NO_GROUND)
            return false;
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int piece = random.nextInt(20);
        if (piece < 7)
            pillar(level, random, origin, 1 + random.nextInt(4));
        else if (piece < 12)
            toppledPillar(level, random, origin, facing);
        else if (piece < 15)
            toppledArch(level, random, origin, facing);
        else
            floor(level, random, origin);
        return true;
    }

    /** A pillar on a Vestige Block, its top broken off: maybe a slab or cracked bricks, and rubble round it. */
    private static void pillar(WorldGenLevel level, RandomSource random, BlockPos origin, int height) {
        int y = ground(level, origin.getX(), origin.getZ(), origin.getY());
        BlockPos base = new BlockPos(origin.getX(), y, origin.getZ());
        level.setBlock(base, ElsewhereBlocks.VESTIGE_BLOCK.defaultBlockState(), 2);
        for (int i = 1; i <= height; i++)
            set(level, base.above(i), pillar(Direction.Axis.Y));
        switch (random.nextInt(3)) {
            case 0 -> set(level, base.above(height + 1), slab(ElsewhereBlocks.VESTIGE_SLAB, SlabType.BOTTOM));
            case 1 -> set(level, base.above(height), ElsewhereBlocks.CRACKED_VESTIGE_BRICKS.defaultBlockState());
            default -> {
            }
        }
        rubble(level, random, origin, 1 + random.nextInt(3));
    }

    /** A stump, and the rest of the pillar lying on the ground beside it, pointing away. */
    private static void toppledPillar(WorldGenLevel level, RandomSource random, BlockPos origin, Direction facing) {
        pillar(level, random, origin, random.nextInt(2));
        int length = 2 + random.nextInt(3);
        for (int i = 2; i < 2 + length; i++)
            lay(level, origin.relative(facing, i), origin.getY(), pillar(facing.getAxis()));
        if (random.nextBoolean())
            lay(level, origin.relative(facing, 2 + length), origin.getY(), ElsewhereBlocks.VESTIGE_BLOCK.defaultBlockState());
    }

    /**
     * An arch fallen flat: two legs lying side by side (one broken short) and the lintel across their ends in bricks,
     * with stairs where it bent down into the legs. Its base still stands where it fell from.
     */
    private static void toppledArch(WorldGenLevel level, RandomSource random, BlockPos origin, Direction facing) {
        Direction side = random.nextBoolean() ? facing.getClockWise() : facing.getCounterClockWise();
        BlockPos start = origin.relative(facing, 1);
        int legs = 3 + random.nextInt(2);
        int broken = 1 + random.nextInt(legs - 1);
        for (int i = 0; i < legs; i++) {
            lay(level, start.relative(facing, i), origin.getY(), pillar(facing.getAxis()));
            if (i < broken)
                lay(level, start.relative(facing, i).relative(side, 3), origin.getY(), pillar(facing.getAxis()));
        }
        BlockPos lintel = start.relative(facing, legs);
        for (int i = 0; i <= 3; i++) {
            BlockState block = i == 0 || i == 3
                ? ElsewhereBlocks.VESTIGE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing.getOpposite())
                    .setValue(StairBlock.HALF, Half.BOTTOM)
                : random.nextInt(3) == 0 ? ElsewhereBlocks.CRACKED_VESTIGE_BRICKS.defaultBlockState()
                    : ElsewhereBlocks.VESTIGE_BRICKS.defaultBlockState();
            if (i != 3 || broken == legs || random.nextBoolean())
                lay(level, lintel.relative(side, i), origin.getY(), block);
        }
        int y = ground(level, origin.getX(), origin.getZ(), origin.getY());
        if (y != NO_GROUND) {
            set(level, new BlockPos(origin.getX(), y + 1, origin.getZ()), pillar(Direction.Axis.Y));
            set(level, new BlockPos(origin.getX(), y + 1, origin.getZ()).relative(side, 3), pillar(Direction.Axis.Y));
        }
    }

    /** A patch of floor, set into the ground: bricks, cracked bricks and a sunk slab here and there, with gaps. */
    private static void floor(WorldGenLevel level, RandomSource random, BlockPos origin) {
        int radius = 2 + random.nextInt(2);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1 || random.nextInt(4) == 0)
                    continue;
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                int y = ground(level, x, z, origin.getY());
                if (y == NO_GROUND)
                    continue;
                BlockPos pos = new BlockPos(x, y, z);
                if (!level.getBlockState(pos).is(Blocks.END_STONE) && !level.getBlockState(pos).is(ElsewhereBlocks.UMBRA_GRASS))
                    continue;
                int pick = random.nextInt(20);
                BlockState block = pick < 10 ? ElsewhereBlocks.VESTIGE_BRICKS.defaultBlockState()
                    : pick < 17 ? ElsewhereBlocks.CRACKED_VESTIGE_BRICKS.defaultBlockState()
                    : slab(ElsewhereBlocks.VESTIGE_BRICK_SLAB, SlabType.BOTTOM);
                level.setBlock(pos, block, 2);
            }
        }
        if (random.nextInt(3) == 0)
            rubble(level, random, origin, 1);
    }

    /** Bricks and slabs fallen on the ground near {@code origin}. */
    private static void rubble(WorldGenLevel level, RandomSource random, BlockPos origin, int count) {
        for (int i = 0; i < count; i++) {
            BlockPos at = origin.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            if (at.getX() == origin.getX() && at.getZ() == origin.getZ())
                continue;
            BlockState block = switch (random.nextInt(4)) {
                case 0 -> ElsewhereBlocks.VESTIGE_BLOCK.defaultBlockState();
                case 1 -> ElsewhereBlocks.CRACKED_VESTIGE_BRICKS.defaultBlockState();
                default -> slab(ElsewhereBlocks.VESTIGE_BRICK_SLAB, SlabType.BOTTOM);
            };
            lay(level, at, origin.getY(), block);
        }
    }

    /** Puts {@code block} on the ground of the column at {@code at}, if it has ground near {@code y}. */
    private static void lay(WorldGenLevel level, BlockPos at, int y, BlockState block) {
        int ground = ground(level, at.getX(), at.getZ(), y);
        if (ground != NO_GROUND)
            set(level, new BlockPos(at.getX(), ground + 1, at.getZ()), block);
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState block) {
        if (level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty())
            level.setBlock(pos, block, 2);
    }

    /**
     * The top solid block of the column within 3 of {@code y} (End stone, Umbra Grass or what is built there), or
     * {@link #NO_GROUND} where there is none or it is under Gloam.
     */
    private static int ground(WorldGenLevel level, int x, int z, int y) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y + 3, z);
        for (; pos.getY() >= y - 4; pos.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty())
                return NO_GROUND;
            if (state.isSolid())
                return pos.getY() > y + 2 ? NO_GROUND : pos.getY();
        }
        return NO_GROUND;
    }

    private static BlockState pillar(Direction.Axis axis) {
        return ElsewhereBlocks.VESTIGE_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState slab(Block slab, SlabType type) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, type);
    }
}
