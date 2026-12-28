package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What comes in at its back goes out at its front at the strength it is set to, or as it comes where that is weaker, and as much of it.
 * It never makes vacuum stronger. It keeps nothing at its front: what is there takes straight from its back, so once it is turned all of
 * it has the new strength at once. At its back it holds a little for a pump to pump into. A new one turns its back to where the vacuum
 * comes from by itself, a wrench has the last word.
 */
public class VacuumRegulatorBlockEntity extends SmartBlockEntity implements PressureHolder {
    private static final int MINUTE = 1200;
    /** What it lets through a tick: as much as a pump at 256 RPM, so no pump before it has to wait for it. */
    public static final float RATE = VacuumPumpBlockEntity.PER_RPM * 256;
    /** How much of each strength it holds at its back: what goes through in 3 seconds. */
    private static final float INLET = RATE * 60;
    /** Too little a minute for its lines to show. */
    private static final float SLACK = 0.01F;
    /** Ticks between two times it tells players what it does, while that changes, and how long it hisses once it is turned down. */
    private static final int TELLS = 4, HISSES = 20;
    private final Passing inlet = new Passing(() -> INLET, this::setChanged);
    private final Brought came = new Brought();
    private ServerScrollValueBehaviour set;
    private LineRun back = LineRun.NONE, front = LineRun.NONE;
    private long looked, counted, hissed = -HISSES;
    private boolean stale = true, changed;
    /** While it asks what is at its back: regulators in a ring would ask each other for ever. */
    private boolean asking;
    /** Whether it stands the right way round for good: once it has found out where the vacuum comes from, or a wrench turned it. */
    private boolean settled;
    /** The strongest that comes in and goes out, and what it was set to a tick ago. */
    private int in, out, was = -1;
    private boolean hisses;
    /** Let through in this tick, and since it last told its lines, and what that comes to a minute, evened out. */
    private float through, moved, perMinute;

    public VacuumRegulatorBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_REGULATOR_ENTITY, pos, state);
    }

    /** New, it is wide open. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        set = new ServerScrollValueBehaviour(this).between(0, (int) Pressure.DEEPEST);
        set.setValue((int) Pressure.DEEPEST);
        behaviours.add(set);
    }

    /** The strongest that it has at its front now, and how much of that. */
    @Override
    public Held held() {
        Held held = new Held();
        for (int strength : strengths())
            if (strength > held.strength()) {
                held.clear();
                held.add(strength, drain(strength, Float.MAX_VALUE, true));
            }
        return held;
    }

    @Override
    public int strength() {
        return out;
    }

    @Override
    public float size() {
        return 0;
    }

    @Override
    public boolean takes() {
        return false;
    }

    /** What is at its back it only takes from. */
    @Override
    public boolean opensAt(Direction side) {
        return side == getBlockState().getValue(VacuumRegulatorBlock.FACING);
    }

    @Override
    public List<Integer> strengths() {
        if (level == null || level.isClientSide())
            return out == 0 ? List.of() : List.of(out);
        TreeSet<Integer> strengths = new TreeSet<>();
        for (PressureHolder holder : behind())
            for (int strength : holder.strengths())
                strengths.add(Math.min(strength, set()));
        strengths.remove(0);
        return List.copyOf(strengths);
    }

    @Override
    public float drain(int strength, float most, boolean simulate) {
        if (strength == 0 || strength > set())
            return 0;
        float wanted = simulate ? most : Math.min(most, spare()), given = 0;
        for (PressureHolder holder : behind())
            for (int from : holder.strengths())
                if (given < wanted && Math.min(from, set()) == strength)
                    given += ask(holder, from, wanted - given, simulate);
        if (!simulate)
            count(given);
        return given;
    }

    private float ask(PressureHolder holder, int strength, float most, boolean simulate) {
        asking = true;
        try {
            return holder.drain(strength, most, simulate);
        } finally {
            asking = false;
        }
    }

    /** What it still lets through in this tick. */
    private float spare() {
        return level == null || counted != level.getGameTime() ? RATE : Math.max(0, RATE - through);
    }

    private void count(float amount) {
        through = RATE - spare() + amount;
        counted = level.getGameTime();
        moved += amount;
    }

    /** What it takes from: what a pump put in goes first. */
    private List<PressureHolder> behind() {
        if (asking)
            return List.of();
        List<PressureHolder> behind = new ArrayList<>(List.of(inlet));
        behind.addAll(back.vessels(level));
        behind.removeIf(holder -> holder == this || !holder.gives());
        return behind;
    }

    /** What a pump that pumps into its back fills. */
    PressureHolder inlet() {
        return inlet;
    }

    /** The strength it is set to. 0 shuts it. */
    public int set() {
        return set.getValue();
    }

    public void set(int strength) {
        set.setValue(strength);
    }

    /** The strongest that comes in at its back. */
    public int comesIn() {
        return in;
    }

    /** The strongest that goes out at its front. */
    public int goesOut() {
        return out;
    }

    /** For a moment, once it is turned below what comes in. */
    public boolean hisses() {
        return hisses;
    }

    void lookAgain() {
        stale = true;
    }

    /** From now on only a wrench turns it. */
    void settle() {
        settled = true;
        setChanged();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        Direction facing = getBlockState().getValue(VacuumRegulatorBlock.FACING);
        if (stale || level.getGameTime() - looked >= 20) {
            stale = false;
            looked = level.getGameTime();
            back = LineRun.reach(level, worldPosition, facing.getOpposite());
            front = LineRun.reach(level, worldPosition, facing);
        }
        List<PressureHolder> from = back.vessels(level), to = front.vessels(level);
        to.removeAll(from);
        if (!settled && backwards(from, to)) {
            stale = true;
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(VacuumRegulatorBlock.FACING, facing.getOpposite()));
            return;
        }
        long now = level.getGameTime();
        for (PressureHolder holder : behind())
            for (int strength : holder.strengths())
                came.bring(strength, now);
        int wasIn = in, wasOut = out;
        in = came.otherThan(0, now);
        out = Math.min(in, set());
        if (set() < was && in > set())
            hissed = now;
        was = set();
        push(to);
        if (now % Frost.STEP == 0)
            frost();
        boolean hissing = now - hissed < HISSES;
        changed |= in != wasIn || out != wasOut;
        if (hissing != hisses || changed && now % TELLS == 0) {
            hisses = hissing;
            changed = false;
            sendData();
        }
    }

    /** Fills what is at its front. What a pump or an engine there takes, they take themselves. */
    private void push(List<PressureHolder> to) {
        if (set() == 0) {
            to.forEach(holder -> holder.brought(0));
            return;
        }
        Transfer.move(null, List.of(this), to, spare(), level.getGameTime());
    }

    /**
     * Whether the vacuum comes from its front. How the player stood when they placed it says little about that, and the wrong way round it
     * would let nothing through. A pump that pumps towards it tells, else the side with the stronger vacuum, or with more of it where both
     * are alike. While there is no vacuum on either side, it waits for some.
     */
    private boolean backwards(List<PressureHolder> from, List<PressureHolder> to) {
        if (back.feeds().isEmpty() != front.feeds().isEmpty()) {
            settle();
            return back.feeds().isEmpty();
        }
        int behind = strongest(from), ahead = strongest(to);
        if (behind == 0 && ahead == 0)
            return false;
        settle();
        return ahead != behind ? ahead > behind : amount(to) > amount(from);
    }

    private static int strongest(List<PressureHolder> holders) {
        return holders.stream().filter(PressureHolder::gives).flatMap(holder -> holder.strengths().stream()).max(Integer::compare).orElse(0);
    }

    private static double amount(List<PressureHolder> holders) {
        return holders.stream().filter(PressureHolder::gives).mapToDouble(PressureHolder::amount).sum();
    }

    private void frost() {
        perMinute = (perMinute + moved * MINUTE / Frost.STEP) / 2;
        moved = 0;
        if (perMinute < SLACK)
            perMinute = 0;
        int frost = getBlockState().getValue(Frost.LEVEL), next = Frost.next(frost, perMinute);
        if (perMinute > 0 || frost > 0) {
            VacuumPumpBlockEntity.tell(level, back, worldPosition, comesIn(), perMinute, false);
            VacuumPumpBlockEntity.tell(level, front, worldPosition, goesOut(), perMinute, true);
        }
        if (next != frost)
            level.setBlock(worldPosition, getBlockState().setValue(Frost.LEVEL, next), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!clientPacket) {
            inlet.write(view);
            view.putBoolean("Settled", settled);
            return;
        }
        view.putInt("In", in);
        view.putInt("Out", out);
        view.putBoolean("Hisses", hisses);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        if (!clientPacket) {
            inlet.read(view);
            settled = view.getBooleanOr("Settled", false);
            return;
        }
        in = view.getIntOr("In", 0);
        out = view.getIntOr("Out", 0);
        hisses = view.getBooleanOr("Hisses", false);
    }
}
