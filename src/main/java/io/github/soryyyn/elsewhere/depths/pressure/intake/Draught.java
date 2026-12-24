package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.AllBlockTags;
import com.zurrtum.create.AllBlocks;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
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
 * Where air goes that a mouth draws in: every open cell near it knows the farthest place on its way to the mouth that it can see, so
 * things fly straight in the open and turn at corners. The pull is spent on the way: a step costs little in a narrow passage and a
 * lot where the air can come from everywhere, so one law gives a short reach in the open and a long one in a passage.
 */
public final class Draught {
    private static final int CELLS = 6000;
    /** Steps in a passage for each atm, and how much wider than the mouth air may flow before a step costs more. */
    private static final double STEPS = 10, WIDE = 1.5;
    /** What a thing at the bars still has to go, since its middle never gets to the block's. */
    private static final double BARS = 0.3;
    private static final byte SHUT = 1, OPEN = 2, PARTLY = 3;

    public static final class Cell {
        public final BlockPos pos;
        /** What it draws towards; none right before the mouth. */
        private @Nullable Cell aim;
        /** Blocks to go. */
        private double way;
        private boolean done;

        private Cell(BlockPos pos) {
            this.pos = pos;
        }

        public boolean atMouth() {
            return aim == null;
        }

        public double way() {
            return way;
        }
    }

    private record Step(Cell cell, double way) {
    }

    private final Level level;
    private final Direction facing;
    private final int mouths;
    private final double budget;
    private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap<>();
    /** The mouth's own blocks, with the cell before each. */
    private final Long2ObjectOpenHashMap<Cell> inside = new Long2ObjectOpenHashMap<>();
    private final Long2ByteOpenHashMap known = new Long2ByteOpenHashMap();
    private final PriorityQueue<Step> open = new PriorityQueue<>((a, b) -> Double.compare(a.way, b.way));
    private final List<Cell> order = new ArrayList<>();
    private final List<BlockPos> leaves = new ArrayList<>(), sand = new ArrayList<>();
    /** For each block of the way: how much of the pull is left there, and how much the air has to spread. */
    private final List<Double> left = new ArrayList<>(), cost = new ArrayList<>();
    private AABB bounds = new AABB(0, 0, 0, 0, 0, 0);
    private int ring, section;
    private double spent;
    private boolean finished;

    public Draught(Level level, List<BlockPos> mouths, Direction facing, float atm) {
        this.level = level;
        this.facing = facing;
        this.mouths = mouths.size();
        budget = atm * STEPS;
        for (BlockPos mouth : mouths) {
            Cell first = new Cell(mouth.relative(facing));
            if (look(first.pos) == SHUT)
                continue;
            first.way = 0.5;
            cells.put(first.pos.asLong(), first);
            inside.put(mouth.asLong(), first);
            open.add(new Step(first, first.way));
        }
    }

    /** Goes on for so many cells, and says whether that was all of it. Before that it is of no use. */
    public boolean search(int most) {
        for (int i = 0; i < most && !finished; i++)
            if (open.isEmpty() || order.size() >= CELLS)
                finish();
            else
                next(open.poll());
        return finished;
    }

    private void finish() {
        if (spent <= budget) {
            left.add(Math.max(0, 1 - spent / budget));
            cost.add(1D);
        }
        finished = true;
        open.clear();
        known.clear();
        leaves.removeIf(pos -> at(pos) == null);
        sand.removeIf(pos -> !isBeside(pos));
    }

    private void next(Step step) {
        Cell cell = step.cell;
        if (cell.done || step.way != cell.way || cell.aim != null && !sees(cell.pos, cell.aim.pos) && !goesRound(cell))
            return;
        while ((int) cell.way > ring) {
            double each = Math.max(1, Math.sqrt(section / (double) mouths) / WIDE);
            left.add(1 - spent / budget);
            cost.add(each);
            spent += each;
            section = 0;
            ring++;
            if (spent > budget) {
                finish();
                return;
            }
        }
        cell.done = true;
        section++;
        order.add(cell);
        bounds = order.size() == 1 ? new AABB(cell.pos) : bounds.minmax(new AABB(cell.pos));
        for (Direction side : Direction.values())
            reach(cell, side);
    }

    /** Where it can't see what the cell before it draws towards, it draws towards the cell beside it. Says whether its turn is still now. */
    private boolean goesRound(Cell cell) {
        Cell beside = null;
        for (Direction side : Direction.values()) {
            Cell next = cells.get(cell.pos.relative(side).asLong());
            if (next != null && next.done && (beside == null || next.way < beside.way) && passes(next.pos, cell.pos, side.getOpposite()))
                beside = next;
        }
        if (beside == null)
            return false;
        cell.aim = beside;
        double way = beside.way + 1;
        if (way <= cell.way + 1.0E-6)
            return true;
        cell.way = way;
        open.add(new Step(cell, way));
        return false;
    }

    private void reach(Cell cell, Direction side) {
        BlockPos to = cell.pos.relative(side);
        Cell next = cells.get(to.asLong());
        if (next != null && next.done || !passes(cell.pos, to, side))
            return;
        Cell aim = cell.aim == null ? cell : cell.aim;
        double way = aim.way + Math.sqrt(aim.pos.distSqr(to));
        if (next == null)
            cells.put(to.asLong(), next = new Cell(to));
        else if (next.way <= way)
            return;
        next.aim = aim;
        next.way = way;
        open.add(new Step(next, way));
    }

    public boolean isEmpty() {
        return order.isEmpty();
    }

    /** All its cells, from the mouth outwards. */
    public List<Cell> cells() {
        return order;
    }

    public AABB bounds() {
        return bounds;
    }

    /** What it can tear loose of that weight, about from the mouth outwards. */
    List<BlockPos> loose(Weight weight) {
        return weight == Weight.SMALL ? leaves : sand;
    }

    public @Nullable Cell at(BlockPos pos) {
        Cell cell = cells.get(pos.asLong());
        return cell != null && cell.done && cell.way < left.size() ? cell : null;
    }

    private boolean isBeside(BlockPos pos) {
        for (Direction side : Direction.values())
            if (at(pos.relative(side)) != null)
                return true;
        return false;
    }

    /** The cell that carries something: where it stands, or where its middle is, or the one before the mouth it is in. */
    @Nullable Cell carrying(AABB box) {
        Vec3 middle = box.getCenter();
        BlockPos at = BlockPos.containing(middle);
        Cell cell = at(BlockPos.containing(middle.x, box.minY + Math.min(0.5, box.getYsize() / 2), middle.z));
        if (cell == null)
            cell = at(at);
        return cell == null ? inside.get(at.asLong()) : cell;
    }

    /** Whether something there has come up to the mouth, so nothing but the bars is left before it. */
    boolean arrived(Cell cell, AABB box) {
        double half = switch (facing.getAxis()) {
            case X -> box.getXsize();
            case Y -> box.getYsize();
            case Z -> box.getZsize();
        } / 2;
        return cell.atMouth() && togo(cell, box.getCenter()) - half < 0.5 - BARS + 0.05;
    }

    /** Blocks from there to the mouth: along the way to what the cell draws towards, and on from there. */
    public double togo(Cell cell, Vec3 from) {
        if (cell.aim != null)
            return cell.aim.way + from.distanceTo(Vec3.atCenterOf(cell.aim.pos));
        Vec3 off = from.subtract(Vec3.atCenterOf(cell.pos.relative(facing.getOpposite())));
        return off.x * facing.getStepX() + off.y * facing.getStepY() + off.z * facing.getStepZ() - BARS;
    }

    /** How hard the air pulls there, from 0 to 1 in a narrow passage at the mouth, a bit more right before it. */
    public double pull(double togo) {
        int near = Mth.clamp((int) togo, 0, left.size() - 1), far = Math.min(near + 1, left.size() - 1);
        double part = Mth.clamp(togo - near, 0, 1), rest = Mth.lerp(part, left.get(near), left.get(far)), spread = Mth.lerp(part, cost.get(near), cost.get(far));
        return Math.sqrt(Math.max(0, rest) / spread) * (1 + 0.6 * Math.max(0, 1 - togo / 3));
    }

    /** Which way it pulls something there. */
    public Vec3 way(Cell cell, Vec3 from) {
        Vec3 to = cell.aim == null ? Vec3.atCenterOf(cell.pos.relative(facing.getOpposite())) : Vec3.atCenterOf(cell.aim.pos), way = to.subtract(from);
        return way.lengthSqr() < 1.0E-4 ? Vec3.atLowerCornerOf(facing.getOpposite().getUnitVec3i()) : way.normalize();
    }

    private boolean passes(BlockPos from, BlockPos to, Direction side) {
        byte there = look(to), here = look(from);
        return there != SHUT && (there == OPEN || !shuts(to, side)) && (here == OPEN || !shuts(from, side));
    }

    private boolean sees(BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        int steps = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 3);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            if (look(at.set((int) Math.floor(from.getX() + 0.5 + dx * t), (int) Math.floor(from.getY() + 0.5 + dy * t),
                (int) Math.floor(from.getZ() + 0.5 + dz * t))) != OPEN)
                return false;
        }
        return true;
    }

    private byte look(BlockPos pos) {
        long key = pos.asLong();
        byte seen = known.get(key);
        if (seen == 0)
            known.put(key, seen = lookAt(pos));
        return seen;
    }

    private byte lookAt(BlockPos pos) {
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos))
            return SHUT;
        BlockState state = level.getBlockState(pos);
        Weight loose = Weight.of(state);
        if (loose != null)
            loose(loose).add(pos.immutable());
        if (state.isAir() || state.is(BlockTags.LEAVES) || state.is(AllBlockTags.FAN_TRANSPARENT) || state.is(AllBlocks.CRUSHING_WHEEL)
            || state.is(AllBlocks.CRUSHING_WHEEL_CONTROLLER))
            return OPEN;
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty())
            return state.getFluidState().isEmpty() ? OPEN : SHUT;
        boolean x = shuts(shape, Axis.X), y = shuts(shape, Axis.Y), z = shuts(shape, Axis.Z);
        return x && y && z ? SHUT : x || y || z ? PARTLY : OPEN;
    }

    private boolean shuts(BlockPos pos, Direction side) {
        return shuts(level.getBlockState(pos).getCollisionShape(level, pos), side.getAxis());
    }

    private static final double[][] RAYS = {{0.25, 0.25}, {0.25, 0.75}, {0.5, 0.5}, {0.75, 0.25}, {0.75, 0.75}};

    private static boolean shuts(VoxelShape shape, Axis axis) {
        for (double[] ray : RAYS)
            if (shape.min(axis, ray[0], ray[1]) == Double.POSITIVE_INFINITY)
                return false;
        return true;
    }
}
