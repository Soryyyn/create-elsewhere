package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Each tick while it turns, moves vacuum from the holders its back reaches to those its front reaches, whichever way it
 * turns, as Create's pump does: 10 a minute at 64 RPM, what a lung holds, in proportion to its speed. Each strength goes only to holders
 * that take it ({@link Transfer}), and a pump whose back its front reaches takes on its part, so pumps in a row pass it on. What a side
 * reaches it looks up through up to {@link LineRun#PIPES} pipes, again once a second or when something next to it changes. It frosts over
 * by the strongest vacuum at either side ({@link Frost}).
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

    public VacuumPumpBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_PUMP_ENTITY, pos, state);
    }

    public void lookAgain() {
        stale = true;
    }

    /** So it starts on its lines as they are now, not as they were up to a second ago. */
    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        stale = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        if (level.getGameTime() - told >= Frost.STEP)
            frost();
        if (getSpeed() != 0)
            pump();
    }

    private void look() {
        if (!stale && level.getGameTime() - looked < 20)
            return;
        stale = false;
        looked = level.getGameTime();
        Direction facing = getBlockState().getValue(VacuumPumpBlock.FACING);
        back = LineRun.reach(level, worldPosition, facing.getOpposite());
        front = LineRun.reach(level, worldPosition, facing);
    }

    private void pump() {
        look();
        turn = move(rate()) > 0 ? turn + 1 : 0;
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

    /** Before it pumps: what a pump before it put in is still there. */
    private void frost() {
        told = level.getGameTime();
        look();
        int brings = getSpeed() == 0 ? 0 : Math.max(passing.strength(), PressureHolder.strongest(back.vessels(level)));
        if (brings > 0 && front.holders().isEmpty())
            for (BlockPos pipe : front.pipes())
                if (level.getBlockEntity(pipe) instanceof LinePiece piece)
                    piece.flows().hear(worldPosition, brings);
        Frost.settle(level, worldPosition, Math.max(brings, Math.max(back.strongest(level), front.strongest(level))));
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
        return Transfer.move(passing, from, to, most, turn);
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
