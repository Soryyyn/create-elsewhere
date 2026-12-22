package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Each tick while it turns, moves pressure from the holders its back reaches to those its front reaches: a lung's -10 atm a minute at
 * 64 RPM, in proportion to its speed. Turned the other way, it moves it the other way. What a side reaches it looks up
 * through up to {@link LineRun#PIPES} pipes, again once a second or when something next to it changes. While it moves
 * pressure, it and the pipes on the way frost over, the more the more it moves ({@link Frost}).
 */
public class VacuumPumpBlockEntity extends KineticBlockEntity {
    private static final int MINUTE = 1200;
    /** Pressure moved a tick for each RPM: at 64 RPM, a lung's -10 atm a minute. */
    public static final float PER_RPM = Pressure.DEEPEST / 64 / MINUTE;
    private LineRun back = LineRun.NONE, front = LineRun.NONE;
    private long looked, told;
    private boolean stale = true;
    /** Pressure moved since it last told its lines, and what that comes to in atm a minute, evened out. */
    private float moved, perMinute;

    public VacuumPumpBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_PUMP_ENTITY, pos, state);
    }

    public void lookAgain() {
        stale = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        if (getSpeed() != 0)
            pump();
        if (level.getGameTime() - told >= Frost.STEP)
            frost();
    }

    private void pump() {
        Direction facing = getBlockState().getValue(VacuumPumpBlock.FACING);
        if (stale || level.getGameTime() - looked >= 20) {
            stale = false;
            looked = level.getGameTime();
            back = LineRun.reach(level, worldPosition, facing.getOpposite());
            front = LineRun.reach(level, worldPosition, facing);
        }
        boolean forward = getSpeed() > 0;
        moved += move(holders(forward ? back : front), holders(forward ? front : back), Math.abs(getSpeed()) * PER_RPM);
    }

    private void frost() {
        told = level.getGameTime();
        perMinute = getSpeed() == 0 ? 0 : (perMinute + moved * MINUTE / Frost.STEP) / 2;
        moved = 0;
        int frost = getBlockState().getValue(Frost.LEVEL), next = Frost.next(frost, perMinute);
        if (perMinute > 0 || frost > 0) {
            tell(back, getSpeed() < 0);
            tell(front, getSpeed() > 0);
        }
        if (next != frost)
            level.setBlock(worldPosition, getBlockState().setValue(Frost.LEVEL, next), Block.UPDATE_CLIENTS);
    }

    private void tell(LineRun run, boolean into) {
        for (BlockPos pipe : run.pipes())
            if (level.getBlockEntity(pipe) instanceof VacuumLineBlockEntity line)
                line.flow(worldPosition, perMinute, into);
    }

    private List<PressureHolder> holders(LineRun run) {
        List<PressureHolder> holders = new ArrayList<>();
        for (BlockPos place : run.holders())
            if (PressureHolder.at(level, place) instanceof PressureHolder holder && !holders.contains(holder))
                holders.add(holder);
        return holders;
    }

    /** Moves up to most from one side's holders to the other's, never more than both can, and says how much. */
    private static float move(List<PressureHolder> from, List<PressureHolder> to, float most) {
        to.removeAll(from);
        float there = 0, room = 0;
        for (PressureHolder holder : from)
            there += holder.drain(most, true);
        for (PressureHolder holder : to)
            room += holder.fill(most, true);
        float moving = Math.min(most, Math.min(there, room));
        if (moving <= 0)
            return 0;
        float taken = 0;
        for (PressureHolder holder : from)
            taken += holder.drain(moving - taken, false);
        float given = 0;
        for (PressureHolder holder : to)
            given += holder.fill(taken - given, false);
        return given;
    }
}
