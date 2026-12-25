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
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Keeps what its front reaches at the VU it is set to, by itself: where that pulls less, what its back reaches pulls on it, but never
 * harder than that pulls itself; where it pulls more, air gets in, and what that takes away is gone. No line holds anything, so it
 * holds a little itself, at its front: that is what a line with nothing else on it feels. At its back it holds as much, for a pump
 * to pump into. A new one turns its back to where the vacuum comes from by itself, a wrench has the last word.
 */
public class VacuumRegulatorBlockEntity extends SmartBlockEntity implements PressureHolder {
    private static final int MINUTE = 1200;
    /** What it passes on or lets go a tick: as much as a pump at 256 RPM, so no pump before it has to wait for it. */
    public static final float RATE = VacuumPumpBlockEntity.PER_RPM * 256;
    /** So small that a line with nothing on it goes from 0 to 10 VU in 3 seconds, while the hand is still on the wheel. */
    public static final float SIZE = RATE * 60 / Pressure.DEEPEST;
    /** The VU by which what it holds may be off before it lets air in, or it would hiss at every rounding. */
    private static final float SLACK = 0.01F;
    /** The VU by which two sides may differ and still pull alike, as goggles show it. */
    private static final float SAME = 0.05F;
    /** Ticks between two times it tells players what it does, while that changes. */
    private static final int TELLS = 4;
    private final Held held = new Held();
    private final Inlet inlet = new Inlet();
    private ServerScrollValueBehaviour set;
    private LineRun back = LineRun.NONE, front = LineRun.NONE;
    private long looked;
    private boolean stale = true, changed;
    /** Whether it stands the right way round for good: once it has found out where the vacuum comes from, or a wrench turned it. */
    private boolean settled;
    /** How hard what is at its back and at its front pulls, in VU, and what it lets go a tick. */
    private float in, out, lost;
    /** Passed on since it last told its lines, and what that comes to in VU a minute, evened out. */
    private float moved, perMinute;

    public VacuumRegulatorBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_REGULATOR_ENTITY, pos, state);
    }

    /** New, it is wide open: whatever is at its front keeps what it holds until the player turns the wheel. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        set = new ServerScrollValueBehaviour(this).between(0, (int) Pressure.DEEPEST);
        set.setValue((int) Pressure.DEEPEST);
        behaviours.add(set);
    }

    @Override
    public Held held() {
        return held;
    }

    @Override
    public float size() {
        return SIZE;
    }

    /** What is at its back it only takes from. */
    @Override
    public boolean opensAt(Direction side) {
        return side == getBlockState().getValue(VacuumRegulatorBlock.FACING);
    }

    /** What a pump that pumps into its back fills. */
    PressureHolder inlet() {
        return inlet;
    }

    /** The VU it is set to. */
    public int set() {
        return set.getValue();
    }

    public void set(int vu) {
        set.setValue(vu);
    }

    /** How hard what is at its back pulls, in VU. */
    public float comesIn() {
        return in;
    }

    /** How hard what is at its front pulls, in VU. */
    public float goesOut() {
        return out;
    }

    /** Whether it is letting air in. */
    public boolean hisses() {
        return lost > 0;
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
        to.add(this);
        float wasIn = in, wasOut = out;
        boolean hissed = hisses();
        in = Math.max(pull(from), pull(List.of(inlet)));
        float passed = pass(List.of(inlet), to, RATE);
        passed += pass(from, to, RATE - passed);
        sate(from, to);
        lost = letAirIn(to);
        out = pull(to);
        moved += passed;
        if (level.getGameTime() % Frost.STEP == 0)
            frost();
        changed |= Math.abs(in - wasIn) > 1E-4F || Math.abs(out - wasOut) > 1E-4F;
        if (hisses() != hissed || changed && level.getGameTime() % TELLS == 0) {
            changed = false;
            sendData();
        }
    }

    /**
     * Whether the vacuum comes from its front. How the player stood when they placed it says little about that, and the wrong way round it
     * would only let air in there. A pump that pumps towards it tells, else the side that pulls harder, or has more to give where both pull
     * alike. While there is no vacuum on either side, it waits for some.
     */
    private boolean backwards(List<PressureHolder> from, List<PressureHolder> to) {
        if (back.feeds().isEmpty() != front.feeds().isEmpty()) {
            settle();
            return back.feeds().isEmpty();
        }
        List<PressureHolder> behind = from.stream().filter(PressureHolder::gives).toList(), ahead = to.stream().filter(PressureHolder::gives).toList();
        float harder = pull(ahead) - pull(behind);
        if (Math.max(pull(ahead), pull(behind)) <= SAME)
            return false;
        settle();
        return Math.abs(harder) > SAME ? harder > 0 : has(ahead) > has(behind);
    }

    private static double has(List<PressureHolder> holders) {
        return holders.stream().mapToDouble(PressureHolder::pressure).sum();
    }

    /** How hard they pull together, as if they were one vessel, in VU. */
    private static float pull(List<PressureHolder> holders) {
        float pressure = 0, size = 0;
        for (PressureHolder holder : holders) {
            pressure += holder.pressure();
            size += holder.size();
        }
        return PressureHolder.vu(pressure, size);
    }

    /**
     * Lets one side pull on the other, until that pulls as hard as is set, or as hard as the first does by then. The weakest goes first, and
     * only where it still pulls harder than what is there, as with a pump. Says how much went through.
     */
    private float pass(List<PressureHolder> from, List<PressureHolder> to, float most) {
        float pulls = Math.min(set(), pull(from));
        List<PressureHolder> weaker = new ArrayList<>(to);
        weaker.removeIf(holder -> !holder.takes() || holder.vu() >= pulls);
        if (weaker.isEmpty() || most <= 0)
            return 0;
        List<PressureHolder> both = new ArrayList<>(from);
        both.addAll(weaker);
        float until = Math.min(pulls, pull(both)), wanted = 0;
        for (PressureHolder holder : weaker)
            wanted += wants(holder, until);
        if (wanted <= 0)
            return 0;
        List<VacuumPumpBlockEntity.Side> gives = new ArrayList<>();
        TreeSet<Integer> strengths = new TreeSet<>();
        for (PressureHolder holder : from) {
            gives.add(holder::drain);
            strengths.addAll(holder.held().strengths());
        }
        float passed = 0, part = Math.min(1, most / wanted);
        for (PressureHolder holder : weaker) {
            float left = wants(holder, until) * part;
            for (int strength : strengths)
                if (left > 0) {
                    float taken = VacuumPumpBlockEntity.share(gives, strength, holder.fill(strength, left, true));
                    holder.fill(strength, taken, false);
                    left -= taken;
                    passed += taken;
                }
        }
        return passed;
    }

    /** Tells those at its front that will not pull any harder. What a pump put in at its back counts once that pump can't make it stronger. */
    private void sate(List<PressureHolder> from, List<PressureHolder> to) {
        float strongest = pull(from), pumped = pull(List.of(inlet));
        if (inlet.sated || pumped >= set())
            strongest = Math.max(strongest, pumped);
        inlet.sated = false;
        strongest = Math.min(set(), strongest);
        for (PressureHolder holder : to)
            if (strongest > SLACK && holder.vu() >= strongest - SLACK)
                holder.sated();
    }

    private static float wants(PressureHolder holder, float vu) {
        return Math.max(0, vu * holder.size() - holder.pressure());
    }

    /** Lets go of what pulls harder than is set, and says how much. */
    private float letAirIn(List<PressureHolder> holders) {
        float over = 0;
        List<PressureHolder> stronger = new ArrayList<>(holders);
        stronger.removeIf(holder -> !holder.gives() || holder.vu() <= set() + SLACK);
        for (PressureHolder holder : stronger)
            over += holder.pressure() - set() * holder.size();
        float part = Math.min(1, RATE / over), gone = 0;
        for (PressureHolder holder : stronger)
            gone += holder.drain((holder.pressure() - set() * holder.size()) * part);
        return gone;
    }

    private void frost() {
        perMinute = (perMinute + moved * MINUTE / Frost.STEP) / 2;
        moved = 0;
        if (perMinute < SLACK)
            perMinute = 0;
        int frost = getBlockState().getValue(Frost.LEVEL), next = Frost.next(frost, perMinute);
        if (perMinute > 0 || frost > 0) {
            VacuumPumpBlockEntity.tell(level, back, worldPosition, perMinute, false);
            VacuumPumpBlockEntity.tell(level, front, worldPosition, perMinute, true);
        }
        if (next != frost)
            level.setBlock(worldPosition, getBlockState().setValue(Frost.LEVEL, next), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, "Pressure");
        if (!clientPacket) {
            inlet.held.write(view, "Inlet");
            view.putBoolean("Settled", settled);
            return;
        }
        view.putFloat("In", in);
        view.putFloat("Out", out);
        view.putFloat("Lost", lost);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, "Pressure", Held.BOTTOM);
        if (!clientPacket) {
            inlet.held.read(view, "Inlet", Held.BOTTOM);
            settled = view.getBooleanOr("Settled", false);
            return;
        }
        in = view.getFloatOr("In", 0);
        out = view.getFloatOr("Out", 0);
        lost = view.getFloatOr("Lost", 0);
    }

    /** What it holds at its back. */
    private class Inlet implements PressureHolder {
        private final Held held = new Held();
        private boolean sated;

        @Override
        public Held held() {
            return held;
        }

        @Override
        public float size() {
            return SIZE;
        }

        @Override
        public void sated() {
            sated = true;
        }

        @Override
        public void setChanged() {
            VacuumRegulatorBlockEntity.this.setChanged();
        }
    }
}
