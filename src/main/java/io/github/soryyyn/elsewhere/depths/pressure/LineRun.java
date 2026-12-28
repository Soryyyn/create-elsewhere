package io.github.soryyyn.elsewhere.depths.pressure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * A run of vacuum lines: the holders it joins, the pipes and gauges on the way, the pumps whose backs it ends at, which take on what
 * is pumped into it, and those whose fronts it ends at, which pump into it. It never goes through a pump, nor into chunks that are not
 * loaded. It ends after {@link #PIPES} pipes, but those with a cable round them ({@link LineCable}) don't count.
 */
public record LineRun(List<BlockPos> holders, List<BlockPos> pipes, List<BlockPos> pumps, List<BlockPos> feeds) {
    public static final int PIPES = 64;
    public static final LineRun NONE = new LineRun(List.of(), List.of(), List.of(), List.of());

    /** What that side of the block at from reaches, right beside it or through pipes. */
    public static LineRun reach(Level level, BlockPos from, Direction side) {
        BlockPos start = from.relative(side);
        if (!level.isLoaded(start))
            return NONE;
        BlockState beside = level.getBlockState(start);
        if (isBack(beside, side))
            return new LineRun(List.of(), List.of(), List.of(start), List.of());
        if (!VacuumLineBlock.isOpenAt(beside, side.getOpposite()))
            return new LineRun(PressureHolder.at(level, start, side.getOpposite()) != null ? List.of(start) : List.of(), List.of(), List.of(),
                isFront(beside, side) ? List.of(start) : List.of());
        return walk(level, start, new HashSet<>(List.of(from, start)));
    }

    /** Whether that is a pump whose back one meets going that way, or a regulator, which takes on what is pumped into it as a pump does. */
    private static boolean isBack(BlockState state, Direction going) {
        return state.getBlock() instanceof VacuumPumpBlock && state.getValue(VacuumPumpBlock.FACING) == going
            || state.getBlock() instanceof VacuumRegulatorBlock && state.getValue(VacuumRegulatorBlock.FACING) == going;
    }

    /** Whether that is one whose front one meets going that way. */
    private static boolean isFront(BlockState state, Direction going) {
        return isBack(state, going.getOpposite());
    }

    /** The run a pipe is part of. */
    public static LineRun of(Level level, BlockPos pipe) {
        return walk(level, pipe, new HashSet<>(List.of(pipe)));
    }

    /** The holders it joins, each once however many blocks of it the run meets. */
    List<PressureHolder> vessels(Level level) {
        List<PressureHolder> vessels = new ArrayList<>();
        for (BlockPos place : holders)
            if (PressureHolder.at(level, place) instanceof PressureHolder holder && !vessels.contains(holder))
                vessels.add(holder);
        return vessels;
    }

    /** Whether anything on it holds vacuum, if only a regulator that is pumped into. */
    public boolean holds(Level level) {
        return !holders.isEmpty() || pumps.stream().anyMatch(pos -> level.getBlockEntity(pos) instanceof VacuumRegulatorBlockEntity);
    }

    /** The strengths of what it joins, the weakest first. With no holder on it that is what a pump brings a regulator's back, or another pump. */
    public List<Integer> strengths(Level level) {
        if (holders.isEmpty()) {
            Stream<Integer> brought = pumps.stream().map(pos -> level.getBlockEntity(pos) instanceof VacuumRegulatorBlockEntity next ? next.comesIn() : 0);
            Stream<Integer> passes = !pipes.isEmpty() && level.getBlockEntity(pipes.getFirst()) instanceof LinePiece piece ? piece.flows().strengths().stream() : Stream.empty();
            return Stream.concat(brought, passes).filter(strength -> strength > 0).distinct().sorted().toList();
        }
        return vessels(level).stream().flatMap(holder -> holder.strengths().stream()).distinct().sorted().toList();
    }

    /** The strongest of them, 0 if there is no vacuum in it. */
    public int strongest(Level level) {
        List<Integer> strengths = strengths(level);
        return strengths.isEmpty() ? 0 : strengths.getLast();
    }

    /** How full what it joins is, from 0 to 1, as if it were one holder. */
    public float full(Level level) {
        float amount = 0, capacity = 0;
        for (PressureHolder holder : vessels(level)) {
            if (holder.size() == 0)
                continue;
            amount += holder.amount();
            capacity += holder.capacity();
        }
        return capacity == 0 ? 0 : Math.min(1, amount / capacity);
    }

    /** How far down it goes. */
    public int lowest() {
        return pipes.stream().mapToInt(BlockPos::getY).min().orElse(0);
    }

    /** How far down it goes with the Foot Valves it ends at. */
    int deepest(Level level) {
        return holders.stream().filter(pos -> level.getBlockEntity(pos) instanceof FootValveBlockEntity).mapToInt(BlockPos::getY).reduce(lowest(), Math::min);
    }

    private static LineRun walk(Level level, BlockPos first, Set<BlockPos> seen) {
        List<BlockPos> holders = new ArrayList<>(), pipes = new ArrayList<>(), pumps = new ArrayList<>(), feeds = new ArrayList<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(first));
        int counted = 0;
        while (!next.isEmpty() && counted < PIPES && pipes.size() < VacuumLineBlock.MOST) {
            BlockPos pipe = next.poll();
            pipes.add(pipe);
            BlockState state = level.getBlockState(pipe);
            if (VacuumLineBlock.cable(state) == LineCable.NONE)
                counted++;
            for (Direction out : Direction.values()) {
                BlockPos there = pipe.relative(out);
                if (!VacuumLineBlock.isOpenAt(state, out) || !level.isLoaded(there) || seen.contains(there))
                    continue;
                BlockState beside = level.getBlockState(there);
                if (isFront(beside, out))
                    feeds.add(there);
                List<BlockPos> joined = isBack(beside, out) ? pumps : PressureHolder.at(level, there, out.getOpposite()) != null ? holders : null;
                if (VacuumLineBlock.isOpenAt(beside, out.getOpposite()))
                    next.add(there);
                else if (joined != null)
                    joined.add(there);
                else
                    // Another pipe of the run may still meet it on a side that is open.
                    continue;
                seen.add(there);
            }
        }
        return new LineRun(holders, pipes, pumps, feeds);
    }
}
