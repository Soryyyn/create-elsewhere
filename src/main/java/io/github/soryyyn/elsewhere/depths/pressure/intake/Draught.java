package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.AllBlockTags;
import com.zurrtum.create.AllBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The air a mouth draws in: a straight beam before each of its blocks, one block long for each whole strength, up to the first wall. What
 * stands beside it is left alone.
 */
public final class Draught {
    /** What a thing at the bars still has to go, since its middle never gets to the block's. */
    private static final double BARS = 0.3;
    /** The part of the pull that is left at the far end. */
    private static final double FAR = 0.4;
    /** How far ahead of a thing the point on the beam's middle line is that it is drawn to: the closer, the sooner it is in line. */
    private static final double AHEAD = 2;

    /** An open block of the beam, and how many lie between it and the mouth. */
    public record Cell(BlockPos pos, int way) {
        public boolean atMouth() {
            return way == 0;
        }
    }

    /**
     * A block of the mouth.
     *
     * @param pos    the block of the world its middle is in
     * @param middle where that is now: on a contraption it is seldom the middle of a block of the world
     * @param was    where it was a tick ago
     * @param free   how many blocks before it are free of what it is built onto
     */
    record Opening(BlockPos pos, Vec3 middle, Vec3 was, int free) {
        static Opening at(BlockPos pos) {
            Vec3 middle = Vec3.atCenterOf(pos);
            return new Opening(pos, middle, middle, Integer.MAX_VALUE);
        }

        /** How far it moved this tick. */
        Vec3 moves() {
            return middle.subtract(was);
        }

        /** How something moves that it takes along at its bars. */
        Vec3 rides(Vec3 from) {
            return moves().add(middle.subtract(from).scale(0.4));
        }

        /** How far something is from where it went this tick. */
        double far(Vec3 from) {
            Vec3 moves = moves();
            double part = moves.lengthSqr() == 0 ? 0 : Mth.clamp(from.subtract(was).dot(moves) / moves.lengthSqr(), 0, 1);
            return was.add(moves.scale(part)).distanceTo(from);
        }
    }

    private final Level level;
    private final List<Opening> mouths;
    private final Direction facing;
    private final Vec3 mouth, inwards;
    private final int reach;
    private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap<>();
    /** The mouth's own blocks, with the cell before each. */
    private final Long2ObjectOpenHashMap<Cell> inside = new Long2ObjectOpenHashMap<>();
    private final List<Cell> order = new ArrayList<>();
    private final List<BlockPos> leaves = new ArrayList<>(), sand = new ArrayList<>();
    private AABB bounds;

    public Draught(Level level, List<BlockPos> mouths, Direction facing, float pulls) {
        this(mouths.stream().map(Opening::at).toList(), level, facing, pulls);
    }

    Draught(List<Opening> mouths, Level level, Direction facing, float pulls) {
        this.level = level;
        this.mouths = mouths;
        this.facing = facing;
        mouth = mouths.getFirst().middle;
        inwards = Vec3.atLowerCornerOf(facing.getOpposite().getUnitVec3i());
        reach = Mth.floor(pulls);
        bounds = new AABB(mouths.getFirst().pos);
        List<Opening> open = new ArrayList<>(mouths);
        for (int way = 0; way < reach; way++)
            for (Opening from : List.copyOf(open))
                if (way >= from.free || !reach(from.pos, way))
                    open.remove(from);
    }

    /** Adds the block so far before that one of the mouth, and says whether the beam goes on behind it. */
    private boolean reach(BlockPos from, int way) {
        BlockPos pos = from.relative(facing, way + 1);
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos))
            return false;
        BlockState state = level.getBlockState(pos);
        Weight loose = Weight.of(state);
        boolean open = isOpen(state, pos);
        // What it tears loose flies off from where it was, so that is part of the beam even if nothing gets past it
        if (!open && loose == null)
            return false;
        if (loose != null)
            loose(loose).add(pos);
        Cell cell = new Cell(pos, way);
        cells.put(pos.asLong(), cell);
        order.add(cell);
        if (way == 0)
            inside.put(from.asLong(), cell);
        bounds = bounds.minmax(new AABB(from)).minmax(new AABB(pos));
        return open;
    }

    private boolean isOpen(BlockState state, BlockPos pos) {
        if (state.isAir() || state.is(BlockTags.LEAVES) || state.is(AllBlockTags.FAN_TRANSPARENT) || state.is(AllBlocks.CRUSHING_WHEEL)
            || state.is(AllBlocks.CRUSHING_WHEEL_CONTROLLER))
            return true;
        VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() ? state.getFluidState().isEmpty() : !shuts(shape, facing.getAxis());
    }

    private static final double[][] RAYS = {{0.25, 0.25}, {0.25, 0.75}, {0.5, 0.5}, {0.75, 0.25}, {0.75, 0.75}};

    private static boolean shuts(VoxelShape shape, Axis axis) {
        for (double[] ray : RAYS)
            if (shape.min(axis, ray[0], ray[1]) == Double.POSITIVE_INFINITY)
                return false;
        return true;
    }

    public boolean isEmpty() {
        return order.isEmpty();
    }

    int reach() {
        return reach;
    }

    /** How far the mouth moves in a tick. */
    double speed() {
        return mouths.getFirst().moves().length();
    }

    /** The block of the mouth that is closest to where something is. */
    Opening nearest(Vec3 to) {
        return mouths.stream().min(Comparator.comparingDouble(mouth -> mouth.middle.distanceToSqr(to))).orElseThrow();
    }

    /** All its cells, from the mouth outwards. */
    public List<Cell> cells() {
        return order;
    }

    /** All its cells and the mouth. */
    public AABB bounds() {
        return bounds;
    }

    /** What it can tear loose of that weight, from the mouth outwards. */
    List<BlockPos> loose(Weight weight) {
        return weight == Weight.SMALL ? leaves : sand;
    }

    public @Nullable Cell at(BlockPos pos) {
        return cells.get(pos.asLong());
    }

    /** The cell that holds something: the one its middle is in, one that is as high as any part of it, or the one before the mouth it is in. */
    @Nullable Cell carrying(AABB box) {
        Vec3 middle = box.getCenter();
        BlockPos at = BlockPos.containing(middle);
        return BlockPos.betweenClosedStream(at.atY(Mth.floor(box.minY)), at.atY(Mth.floor(box.maxY))).map(pos -> {
            Cell cell = at(pos);
            return cell == null ? inside.get(pos.asLong()) : cell;
        }).filter(cell -> cell != null).min(Comparator.comparingDouble(cell -> Math.abs(cell.pos.getY() + 0.5 - middle.y))).orElse(null);
    }

    /** Where in something the beam of that cell gets hold of it: in its middle, or as high as the beam is if that is any part of it. */
    Vec3 hold(Cell cell, AABB box) {
        Vec3 middle = box.getCenter();
        return facing.getAxis() == Axis.Y ? middle : new Vec3(middle.x, Mth.clamp(cell.pos.getY() + 0.5, box.minY, box.maxY), middle.z);
    }

    /** Whether something has come up to the mouth, so nothing but the bars is left before it. */
    boolean arrived(AABB box) {
        double half = switch (facing.getAxis()) {
            case X -> box.getXsize();
            case Y -> box.getYsize();
            case Z -> box.getZsize();
        } / 2;
        return togo(box.getCenter()) - half < 0.5 - BARS + 0.05;
    }

    /** Blocks from there to the bars. */
    public double togo(Vec3 from) {
        return mouth.subtract(from).dot(inwards) - BARS;
    }

    /** How hard the air pulls there, from 0 to 1, a bit more right before the mouth. */
    public double pull(double togo) {
        return Mth.clampedLerp(togo / reach, 1, FAR) * (1 + 0.6 * Math.max(0, 1 - togo / 3));
    }

    /** Which way the air goes. */
    public Vec3 inwards() {
        return inwards;
    }

    /** Which way it pulls something there: into line with the mouth, and to it. */
    public Vec3 way(Cell cell, Vec3 from) {
        double ahead = Math.min(AHEAD, togo(from) + BARS);
        Vec3 off = Vec3.atCenterOf(cell.pos).subtract(from), aside = off.subtract(inwards.scale(off.dot(inwards)));
        return ahead <= 0 ? inwards : aside.add(inwards.scale(ahead)).normalize();
    }
}
