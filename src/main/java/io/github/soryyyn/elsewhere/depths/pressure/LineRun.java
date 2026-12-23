package io.github.soryyyn.elsewhere.depths.pressure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A run of vacuum lines: the holders it joins, the pipes on the way, and the pumps whose backs it ends at, which take on what
 * is pumped into it. It never goes through a pump, nor into chunks that are not loaded. It ends after {@link #PIPES} pipes, and each
 * {@link Collar} on the way lets it go on for as many more.
 */
public record LineRun(List<BlockPos> holders, List<BlockPos> pipes, List<BlockPos> pumps, int collars) {
    public static final int PIPES = 64;
    public static final LineRun NONE = new LineRun(List.of(), List.of(), List.of(), 0);

    /** What that side of the block at from reaches, right beside it or through pipes. */
    public static LineRun reach(Level level, BlockPos from, Direction side) {
        BlockPos start = from.relative(side);
        if (!level.isLoaded(start))
            return NONE;
        BlockState beside = level.getBlockState(start);
        if (isBack(beside, side))
            return new LineRun(List.of(), List.of(), List.of(start), 0);
        if (!VacuumLineBlock.isOpenAt(beside, side.getOpposite()))
            return PressureHolder.at(level, start) != null ? new LineRun(List.of(start), List.of(), List.of(), 0) : NONE;
        return walk(level, start, new HashSet<>(List.of(from, start)));
    }

    /** Whether that is a pump whose back one meets going that way. */
    private static boolean isBack(BlockState state, Direction going) {
        return state.getBlock() instanceof VacuumPumpBlock && state.getValue(VacuumPumpBlock.FACING) == going;
    }

    /** The run a pipe is part of. */
    public static LineRun of(Level level, BlockPos pipe) {
        return walk(level, pipe, new HashSet<>(List.of(pipe)));
    }

    /** How hard what it joins pulls, in atm, as if it were one vessel. */
    public float atm(Level level) {
        float pressure = 0, size = 0;
        Set<PressureHolder> counted = new HashSet<>();
        for (BlockPos place : holders)
            if (PressureHolder.at(level, place) instanceof PressureHolder holder && counted.add(holder)) {
                pressure += holder.pressure();
                size += holder.size();
            }
        return PressureHolder.atm(pressure, size);
    }

    /** What a comet does that hits a line in the void. */
    public static void knock(ServerLevel level, BlockPos hit) {
        Stretch.knock(level, hit);
    }

    /** How far down it goes. */
    public int lowest() {
        return pipes.stream().mapToInt(BlockPos::getY).min().orElse(0);
    }

    private static LineRun walk(Level level, BlockPos first, Set<BlockPos> seen) {
        List<BlockPos> holders = new ArrayList<>(), pipes = new ArrayList<>(), pumps = new ArrayList<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(first));
        int collars = 0;
        while (!next.isEmpty() && pipes.size() < PIPES * (1 + collars)) {
            BlockPos pipe = next.poll();
            pipes.add(pipe);
            BlockState state = level.getBlockState(pipe);
            if (VacuumLineBlock.collar(state) != Collar.NONE)
                collars++;
            for (Direction out : Direction.values()) {
                BlockPos there = pipe.relative(out);
                if (!VacuumLineBlock.isOpenAt(state, out) || !level.isLoaded(there) || !seen.add(there))
                    continue;
                BlockState beside = level.getBlockState(there);
                if (VacuumLineBlock.isOpenAt(beside, out.getOpposite()))
                    next.add(there);
                else if (isBack(beside, out))
                    pumps.add(there);
                else if (PressureHolder.at(level, there) != null)
                    holders.add(there);
            }
        }
        return new LineRun(holders, pipes, pumps, collars);
    }
}
