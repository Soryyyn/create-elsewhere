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

/** A run of vacuum lines: the holders it joins and the pipes on the way. It never goes through a pump. */
public record LineRun(List<BlockPos> holders, List<BlockPos> pipes) {
    public static final int PIPES = 64;
    public static final LineRun NONE = new LineRun(List.of(), List.of());

    /** What that side of the block at from reaches, right beside it or through pipes. */
    public static LineRun reach(Level level, BlockPos from, Direction side) {
        BlockPos start = from.relative(side);
        if (!VacuumLineBlock.isOpenAt(level.getBlockState(start), side.getOpposite()))
            return PressureHolder.at(level, start) != null ? new LineRun(List.of(start), List.of()) : NONE;
        return walk(level, start, new HashSet<>(List.of(from, start)));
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

    private static LineRun walk(Level level, BlockPos first, Set<BlockPos> seen) {
        List<BlockPos> holders = new ArrayList<>(), pipes = new ArrayList<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(first));
        while (!next.isEmpty() && pipes.size() < PIPES) {
            BlockPos pipe = next.poll();
            pipes.add(pipe);
            BlockState state = level.getBlockState(pipe);
            for (Direction out : Direction.values()) {
                BlockPos there = pipe.relative(out);
                if (!VacuumLineBlock.isOpenAt(state, out) || !seen.add(there))
                    continue;
                if (VacuumLineBlock.isOpenAt(level.getBlockState(there), out.getOpposite()))
                    next.add(there);
                else if (PressureHolder.at(level, there) != null)
                    holders.add(there);
            }
        }
        return new LineRun(holders, pipes);
    }
}
