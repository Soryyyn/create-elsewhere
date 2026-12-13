package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.droneport.WaxTank;
import io.github.soryyyn.sticky.ooze.OozeTank;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Presses rotation into the Slime Accumulator or Slimeline Pylon it sits on: a load of
 * {@link StickyConfig#SQUEEZER_IMPACT} SU per RPM on its network, all of which goes into its {@link SlimeNetwork}.
 * The network says whether it presses: while an accumulator on it has room (once they are all full it lets go until
 * one is below {@link #RESUME_BELOW}), or, with no accumulator, while an Ooze Engine is on it.
 * <p>
 * Mysterious Ooze piped into its sides fills the network's empty hoses first: it presses the ooze in instead, |RPM|/16
 * mB a tick.
 */
public class SqueezerBlockEntity extends KineticBlockEntity {
    public static final double RESUME_BELOW = 0.95;
    private static final int SYNC_TICKS = 10;

    private final OozeTank tank = new OozeTank(StickyConfig.SQUEEZER_TANK_MB * WaxTank.MB, this::tankChanged);
    private boolean pressing;
    private boolean filling;
    /** What its network decided at the end of last tick. */
    private boolean wantPress;
    private boolean wantFill;
    private double pressedSu;
    private long pressedAt = -1;
    private boolean syncPending;
    private int syncCooldown;

    public SqueezerBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SQUEEZER, pos, state);
    }

    public OozeTank tank() {
        return tank;
    }

    /** Whether it presses now (a load on its network). */
    public boolean pressing() {
        return pressing;
    }

    /** Whether it presses ooze into an empty hose now. */
    public boolean filling() {
        return filling;
    }

    /** The block it sits on. */
    public BlockPos behind() {
        return worldPosition.relative(getBlockState().getValue(SqueezerBlock.FACING).getOpposite());
    }

    /** The accumulator it sits on (its controller), or null. */
    public @Nullable SlimeAccumulatorBlockEntity accumulator() {
        return SlimeAccumulatorBlockEntity.behind(level, worldPosition,
            getBlockState().getValue(SqueezerBlock.FACING));
    }

    /** Whether it sits on a Slimeline Pylon. */
    public boolean onPylon() {
        return level.getBlockEntity(behind()) instanceof SlimelinePylonBlockEntity;
    }

    /** What it pressed into its network this tick ({@code now}), in SU. */
    double pressedAt(long now) {
        return pressedAt == now ? pressedSu : 0;
    }

    /** Its network's word for next tick: press, and fill empty hoses if it has ooze. */
    void plan(boolean press, boolean fill) {
        wantPress = press;
        wantFill = fill;
    }

    @Override
    public float calculateStressApplied() {
        float impact = pressing ? (float) StickyConfig.SQUEEZER_IMPACT : 0;
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void initialize() {
        super.initialize();
        SlimeNetworks.changed(level);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        SlimeNetworks.changed(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        BlockPos node = SlimeNetworks.nodeAt(level, behind());
        SlimeNetwork network = node == null ? null : SlimeNetworks.at(level, node);
        SlimeNetwork.HoseEnd hose = network == null ? null : network.unfilledHose();
        boolean fill = false;
        if (wantFill && hose != null) {
            // it starts with a good gulp in its tank (or what the hose still needs) and goes on until the tank is
            // empty, so ooze piped in slowly does not make it start and stop every tick
            SlimelinePylonBlockEntity.Hose filled = hose.pylon().hose(hose.offset());
            int missing = filled == null ? 0 : filled.needed() - filled.ooze();
            fill = filling ? tank.millibuckets() > 0
                : tank.millibuckets() >= Math.min(StickyConfig.SQUEEZER_FILL_START_MB, Math.max(1, missing));
        }
        boolean press = network != null && (fill || wantPress);
        if (press != pressing || fill != filling) {
            boolean load = press != pressing;
            pressing = press;
            filling = fill;
            if (load && hasNetwork())
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            setChanged();
            sendData();
        }
        if (syncCooldown > 0)
            syncCooldown--;
        if (syncPending && syncCooldown <= 0) {
            syncPending = false;
            syncCooldown = SYNC_TICKS;
            sendData();
        }
        float speed = Math.abs(getSpeed());
        if (!pressing || speed == 0)
            return;
        if (filling) {
            int mb = Math.min(tank.millibuckets(), Math.max(1, (int) (speed / 16)));
            int went = hose.pylon().fill(hose.offset(), mb);
            if (went > 0)
                tank.drain(went);
            return;
        }
        pressedSu = StickyConfig.SQUEEZER_IMPACT * speed;
        pressedAt = level.getGameTime();
    }

    private void tankChanged() {
        setChanged();
        syncPending = true;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putBoolean("Pressing", pressing);
        view.putBoolean("Filling", filling);
        tank.write(view.child("Ooze"));
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        pressing = view.getBooleanOr("Pressing", false);
        filling = view.getBooleanOr("Filling", false);
        view.child("Ooze").ifPresent(tank::read);
        if (!clientPacket) {
            // as before it was saved, until its network has a say
            wantPress = pressing && !filling;
            wantFill = filling;
        }
    }
}
