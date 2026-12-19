package io.github.soryyyn.elsewhere.ruins.world;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A ruin before it stands in the world. It is first drawn whole, then {@link #fallUp} breaks it. Positions count from the
 * top block of the ground in its middle.
 */
public final class Blueprint {
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    /** What holds a ruin up where the ground falls away below it. */
    private final Map<BlockPos, BlockState> roots = new LinkedHashMap<>();
    final RandomSource random;

    Blueprint(RandomSource random) {
        this.random = random;
    }

    /** How high the ruin still stands in a column. */
    interface BreakHeight {
        double at(int x, int z);
    }

    /** A place in a blueprint, for drawing by rule. */
    interface Painter {
        /** What stands here; null leaves what is there. */
        @Nullable BlockState at(int x, int y, int z);
    }

    void set(int x, int y, int z, BlockState state) {
        blocks.put(new BlockPos(x, y, z), state);
    }

    void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    @Nullable BlockState get(int x, int y, int z) {
        return blocks.get(new BlockPos(x, y, z));
    }

    void paint(int x0, int y0, int z0, int x1, int y1, int z1, Painter painter) {
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    BlockState state = painter.at(x, y, z);
                    if (state != null)
                        set(x, y, z, state);
                }
    }

    /** Takes away the ground that stands higher than the ruin's. */
    void clear(int radius, int top) {
        paint(-radius, 1, -radius, radius, top, radius,
            (x, y, z) -> Math.hypot(x, z) <= radius + 0.3 - y * 0.2 ? Blocks.AIR.defaultBlockState() : null);
    }

    /** Below all that stands on the ground: deeper the nearer it is to the middle, so that it ends in a point. */
    void root(int radius, int depth) {
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double in = 1 - Math.hypot(x, z) / (radius + 0.5);
                int down = (int) (Math.sqrt(Math.max(0, in)) * depth + random.nextDouble() * 2);
                for (int y = 0; y < down; y++)
                    roots.put(new BlockPos(x, -y, z), stone());
            }
    }

    void rootColumn(int x, int z, int depth) {
        for (int y = 0; y < depth; y++)
            roots.put(new BlockPos(x, -y, z), stone());
    }

    BlockState stone() {
        return RuinsBlocks.FALLSTONE.defaultBlockState();
    }

    BlockState bricks() {
        float roll = random.nextFloat();
        return (roll < 0.74f ? RuinsBlocks.FALLSTONE_BRICKS : roll < 0.95f ? RuinsBlocks.CRACKED_FALLSTONE_BRICKS
            : RuinsBlocks.FALLSTONE).defaultBlockState();
    }

    BlockState tiles() {
        float roll = random.nextFloat();
        return (roll < 0.8f ? RuinsBlocks.FALLSTONE_TILES : roll < 0.93f ? RuinsBlocks.CRACKED_FALLSTONE_BRICKS
            : RuinsBlocks.FLICKERTURF).defaultBlockState();
    }

    private static boolean isBrick(BlockState state) {
        return state.is(RuinsBlocks.FALLSTONE_BRICKS) || state.is(RuinsBlocks.CRACKED_FALLSTONE_BRICKS);
    }

    private static class Shard {
        int dx, dy, dz;
        boolean gone;
    }

    /**
     * Breaks off what is higher than {@code breaks}: it comes apart into shards about {@code wide} blocks wide, which have risen further, and further
     * away from the middle, the higher they were. Some are gone. Bricks at the edges fray, and rubble drifts between.
     */
    void fallUp(BreakHeight breaks, double spread, int wide) {
        Map<BlockPos, BlockState> whole = new LinkedHashMap<>(blocks);
        Map<BlockPos, Shard> shards = new HashMap<>();
        Map<BlockPos, Shard> shardOf = new HashMap<>();
        int seed = random.nextInt();
        whole.forEach((pos, state) -> {
            if (!state.isAir() && pos.getY() > breaks.at(pos.getX(), pos.getZ()))
                shardOf.put(pos, shards.computeIfAbsent(nearestSeed(pos, seed, wide), at -> shard(at, breaks, spread, seed)));
        });
        shardOf.keySet().forEach(blocks::remove);
        whole.forEach((pos, state) -> {
            Shard shard = shardOf.get(pos);
            if (shard == null) {
                boolean top = shardOf.containsKey(pos.above());
                if (top && isBrick(state) && random.nextFloat() < 0.55f)
                    blocks.put(pos, RuinsBlocks.FRAYING_FALLSTONE_BRICKS.defaultBlockState());
                return;
            }
            if (shard.gone || shardOf.get(pos.below()) != shard && random.nextFloat() < 0.1f)
                return;
            boolean top = shardOf.get(pos.above()) != shard;
            blocks.put(pos.offset(shard.dx, shard.dy, shard.dz), top && isBrick(state) && random.nextFloat() < 0.45f
                ? RuinsBlocks.FRAYING_FALLSTONE_BRICKS.defaultBlockState() : state);
        });
        shards.forEach((at, shard) -> {
            for (int i = shard.gone ? random.nextInt(3) : random.nextInt(4) / 3; i > 0; i--)
                rubble(at.getX() + shard.dx + random.nextInt(7) - 3, at.getY() + shard.dy + random.nextInt(6),
                    at.getZ() + shard.dz + random.nextInt(7) - 3);
        });
    }

    void rubble(int x, int y, int z) {
        blocks.putIfAbsent(new BlockPos(x, y, z), RuinsBlocks.DRIFTING_RUBBLE.defaultBlockState());
    }

    private static Shard shard(BlockPos at, BreakHeight breaks, double spread, int seed) {
        RandomSource random = RandomSource.create(at.hashCode() * 31L + seed);
        double over = Math.max(0, at.getY() - breaks.at(at.getX(), at.getZ()));
        Vec3 out = new Vec3(at.getX(), 0, at.getZ()).normalize().scale(over * spread);
        Shard shard = new Shard();
        shard.dx = (int) Math.round(out.x + random.nextDouble() - 0.5);
        shard.dz = (int) Math.round(out.z + random.nextDouble() - 0.5);
        shard.dy = 1 + (int) Math.round(over * 0.7 + random.nextDouble() * 2);
        shard.gone = random.nextDouble() < 0.1 + over * 0.022;
        return shard;
    }

    /**
     * The middle of the shard a block is in: of one point in each cube of space, the nearest. Counted along the axes, so
     * that the pieces have straight sides.
     */
    private static BlockPos nearestSeed(BlockPos pos, int seed, int wide) {
        int cx = Math.floorDiv(pos.getX(), wide), cy = Math.floorDiv(pos.getY(), wide), cz = Math.floorDiv(pos.getZ(), wide);
        BlockPos nearest = pos;
        double least = Double.MAX_VALUE;
        for (int x = cx - 1; x <= cx + 1; x++)
            for (int y = cy - 1; y <= cy + 1; y++)
                for (int z = cz - 1; z <= cz + 1; z++) {
                    int mixed = Mth.murmurHash3Mixer(x * 0x9E3779B1 ^ Mth.murmurHash3Mixer(y * 0x85EBCA6B ^ z * 0xC2B2AE35 ^ seed));
                    BlockPos at = new BlockPos(x * wide + Math.floorMod(mixed, wide), y * wide + Math.floorMod(mixed >> 8, wide),
                        z * wide + Math.floorMod(mixed >> 16, wide));
                    double far = Math.max(Math.abs(at.getX() - pos.getX()), Math.max(Math.abs(at.getY() - pos.getY()),
                        Math.abs(at.getZ() - pos.getZ()))) + at.distSqr(pos) * 0.001;
                    if (far < least) {
                        least = far;
                        nearest = at;
                    }
                }
        return nearest;
    }

    /** All of it, moved and turned. */
    void add(Blueprint other, int dx, int dy, int dz) {
        other.roots.forEach((pos, state) -> roots.put(pos.offset(dx, dy, dz), state));
        other.blocks.forEach((pos, state) -> blocks.put(pos.offset(dx, dy, dz), state));
    }

    Blueprint turned(Rotation rotation) {
        Blueprint turned = new Blueprint(random);
        blocks.forEach((pos, state) -> turned.blocks.put(pos.rotate(rotation), state.rotate(rotation)));
        roots.forEach((pos, state) -> turned.roots.put(pos.rotate(rotation), state));
        return turned;
    }

    BoundingBox box(BlockPos origin) {
        BoundingBox box = new BoundingBox(origin);
        blocks.keySet().forEach(pos -> box.encapsulate(pos.offset(origin)));
        roots.keySet().forEach(pos -> box.encapsulate(pos.offset(origin)));
        return box;
    }

    boolean isSame(Blueprint other) {
        return blocks.equals(other.blocks) && roots.equals(other.roots);
    }

    /** Puts it into the world, as far as it is in the box. */
    void build(WorldGenLevel level, BlockPos origin, BoundingBox box, Placed placed) {
        roots.forEach((pos, state) -> {
            BlockPos at = pos.offset(origin);
            if (box.isInside(at) && level.isInsideBuildHeight(at.getY()) && level.getBlockState(at).isAir())
                level.setBlock(at, state, Block.UPDATE_CLIENTS);
        });
        blocks.forEach((pos, state) -> {
            BlockPos at = pos.offset(origin);
            if (!box.isInside(at) || !level.isInsideBuildHeight(at.getY()))
                return;
            level.setBlock(at, state, Block.UPDATE_CLIENTS);
            if (state.getBlock() instanceof WallBlock)
                level.getChunk(at).markPosForPostProcessing(at);
            placed.at(at, state);
        });
    }

    interface Placed {
        void at(BlockPos pos, BlockState state);
    }

    static Direction facing(int dx, int dz) {
        return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST
            : dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
