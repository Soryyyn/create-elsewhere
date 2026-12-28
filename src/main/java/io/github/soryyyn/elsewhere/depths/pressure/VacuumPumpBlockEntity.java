package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Each tick while it turns, moves vacuum from the holders its back reaches to those its front reaches, whichever way it
 * turns, as Create's pump does: 10 a minute at 64 RPM, what a lung holds, in proportion to its speed. Each strength goes only to holders
 * that take it ({@link Transfer}), and a pump whose back its front reaches takes on its part, so pumps in a row pass it on. What a side
 * reaches it looks up through up to {@link LineRun#PIPES} pipes, again once a second or when something next to it changes. While it
 * moves vacuum, it and the pipes on the way frost over, the more the more it moves ({@link Frost}).
 */
public class VacuumPumpBlockEntity extends KineticBlockEntity {
    private static final int MINUTE = 1200;
    /** Vacuum moved a tick for each RPM: at 64 RPM, what a lung holds in a minute. */
    public static final float PER_RPM = PressureHolder.PER_SIZE / 64F / MINUTE;
    private LineRun back = LineRun.NONE, front = LineRun.NONE;
    private long looked, told;
    private boolean stale = true;
    /** Ticks it has moved something without a break. A pump after it would else fill what is empty with whatever happens to come first. */
    private int turn;
    /** What a pump before it put in at its back, a tick's worth at most. */
    private final Passing passing = new Passing(this::rate, this::setChanged);
    /** Vacuum moved since it last told its lines, and in each of the last steps before that: a stroke of a Destabilizer takes 5. */
    private float moved;
    private final float[] steps = new float[5];
    /** What that comes to a minute, evened out, and what its frost goes by: quick to grow, slow to melt. */
    private float evened, perMinute;
    /** The strongest it moved since it last told its lines, and how strong it told them. */
    private int strongest, strength;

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
        float now = move(rate());
        turn = now > 0 ? turn + 1 : 0;
        moved += now;
    }

    /** What it pumps from. */
    LineRun back() {
        return LineRun.reach(level, worldPosition, getBlockState().getValue(VacuumPumpBlock.FACING).getOpposite());
    }

    /** What a pump before it fills. */
    PressureHolder passing() {
        return passing;
    }

    /** The most it moves a tick. */
    private float rate() {
        return Math.abs(getSpeed()) * PER_RPM;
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
        if (strongest > 0 || all == 0)
            strength = strongest;
        strongest = 0;
        perMinute = Math.max(evened, all / steps.length);
        int frost = getBlockState().getValue(Frost.LEVEL), next = Frost.next(frost, perMinute);
        if (perMinute > 0 || frost > 0) {
            tell(level, back, worldPosition, strength, perMinute, false);
            tell(level, front, worldPosition, strength, perMinute, true);
        }
        if (next != frost)
            level.setBlock(worldPosition, getBlockState().setValue(Frost.LEVEL, next), Block.UPDATE_CLIENTS);
    }

    /** Tells the pieces of a run what the pump or regulator there moves. */
    static void tell(Level level, LineRun run, BlockPos pump, int strength, float perMinute, boolean into) {
        for (BlockPos pipe : run.pipes())
            if (level.getBlockEntity(pipe) instanceof LinePiece piece)
                piece.flows().hear(pump, strength, perMinute, into);
    }

    /** Moves up to most from its back to its front, and says how much. */
    private float move(float most) {
        List<PressureHolder> from = back.vessels(level), to = front.vessels(level);
        to.removeAll(from);
        for (BlockPos place : front.pumps())
            if (level.isLoaded(place) && level.getBlockEntity(place) instanceof VacuumPumpBlockEntity next)
                to.add(next.passing());
            else if (level.isLoaded(place) && level.getBlockEntity(place) instanceof VacuumRegulatorBlockEntity next)
                to.add(next.inlet());
        int there = Stream.concat(from.stream(), Stream.of(passing)).flatMap(holder -> holder.strengths().stream()).max(Integer::compare).orElse(0);
        float moved = Transfer.move(passing, from, to, most, turn);
        if (moved > 0)
            strongest = Math.max(strongest, there);
        return moved;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!clientPacket)
            passing.write(view);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        if (!clientPacket)
            passing.read(view);
    }
}
