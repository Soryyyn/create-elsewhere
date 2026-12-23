package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Each tick while it turns, moves pressure from the holders its back reaches to those its front reaches, whichever way it
 * turns, as Create's pump does: a lung's -10 atm a minute at 64 RPM, in proportion to its speed. Holders on one side share
 * alike, and a pump whose back its front reaches takes on its part, so pumps in a row pass it on. What a side reaches it
 * looks up through up to {@link LineRun#PIPES} pipes, again once a second or when something next to it changes. While it
 * moves pressure, it and the pipes on the way frost over, the more the more it moves ({@link Frost}).
 */
public class VacuumPumpBlockEntity extends KineticBlockEntity {
    private static final int MINUTE = 1200;
    /** Pressure moved a tick for each RPM: at 64 RPM, a lung's -10 atm a minute. */
    public static final float PER_RPM = Pressure.DEEPEST / 64 / MINUTE;
    private LineRun back = LineRun.NONE, front = LineRun.NONE;
    private long looked, told;
    private boolean stale = true;
    /** What a pump before it put in at its back and it has not passed on yet, a tick's worth at most. */
    private float held;
    /** Pressure moved since it last told its lines, and in each of the last steps before that: a stroke of a Decompressor takes 5. */
    private float moved;
    private final float[] steps = new float[5];
    /** What that comes to in atm a minute, evened out, and what its frost goes by: quick to grow, slow to melt. */
    private float evened, perMinute;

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
        moved += move(rate());
    }

    /** The most it moves a tick. */
    private float rate() {
        return Math.abs(getSpeed()) * PER_RPM;
    }

    /** Takes on up to so much from a pump before it, and says how much: while it turns, what it can pass on in a tick. */
    private float takeOn(float most, boolean simulate) {
        float taken = Mth.clamp(rate() - held, 0, most);
        if (!simulate && taken > 0) {
            held += taken;
            setChanged();
        }
        return taken;
    }

    private void frost() {
        told = level.getGameTime();
        System.arraycopy(steps, 0, steps, 1, steps.length - 1);
        steps[0] = moved * MINUTE / Frost.STEP;
        moved = 0;
        evened = (evened + steps[0]) / 2;
        if (getSpeed() == 0) {
            Arrays.fill(steps, 0);
            evened = 0;
        }
        float all = 0;
        for (float step : steps)
            all += step;
        perMinute = Math.max(evened, all / steps.length);
        int frost = getBlockState().getValue(Frost.LEVEL), next = Frost.next(frost, perMinute);
        if (perMinute > 0 || frost > 0) {
            tell(back, false);
            tell(front, true);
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

    /** Moves up to most from its back to its front, never more than both can, and says how much. */
    private float move(float most) {
        List<PressureHolder> from = holders(back), to = holders(front);
        to.removeAll(from);
        List<Side> gives = new ArrayList<>(), takes = new ArrayList<>();
        for (PressureHolder holder : from)
            gives.add(holder::drain);
        for (PressureHolder holder : to)
            takes.add(holder::fill);
        for (BlockPos place : front.pumps())
            if (level.isLoaded(place) && level.getBlockEntity(place) instanceof VacuumPumpBlockEntity next)
                takes.add(next::takeOn);
        float there = held, room = 0;
        for (Side side : gives)
            there += side.move(most, true);
        for (Side side : takes)
            room += side.move(most, true);
        float moving = Math.min(most, Math.min(there, room));
        if (moving <= 0)
            return 0;
        float passed = Math.min(held, moving);
        held -= passed;
        float taken = passed + share(gives, moving - passed), given = share(takes, taken);
        held += taken - given;
        if (passed > 0 || taken != given)
            setChanged();
        return given;
    }

    /** Moves so much, the same through each side that can, and what one cannot through the others. Says how much it moved. */
    private static float share(List<Side> sides, float amount) {
        List<Side> open = new ArrayList<>(sides);
        float left = amount;
        while (left > 0 && !open.isEmpty()) {
            float each = left / open.size(), before = left;
            for (Iterator<Side> next = open.iterator(); next.hasNext();) {
                float part = next.next().move(Math.min(each, left), false);
                left -= part;
                if (part < each)
                    next.remove();
            }
            if (left == before)
                break;
        }
        return amount - Math.max(0, left);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!clientPacket)
            view.putFloat("Held", held);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held = view.getFloatOr("Held", 0);
    }

    /** Fills or drains something by up to so much, and says how much. */
    private interface Side {
        float move(float most, boolean simulate);
    }
}
