package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.StickyConfig;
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
 */
public class SqueezerBlockEntity extends KineticBlockEntity {
    public static final double RESUME_BELOW = 0.95;

    private boolean pressing;
    /** What its network decided at the end of last tick. */
    private boolean wantPress;
    private double pressedSu;
    private long pressedAt = -1;

    public SqueezerBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SQUEEZER, pos, state);
    }

    /** Whether it presses now (a load on its network). */
    public boolean pressing() {
        return pressing;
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

    /** Its network's word for next tick: press or not. */
    void plan(boolean press) {
        wantPress = press;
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
        boolean press = network != null && wantPress;
        if (press != pressing) {
            pressing = press;
            if (hasNetwork())
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            setChanged();
            sendData();
        }
        float speed = Math.abs(getSpeed());
        if (!pressing || speed == 0)
            return;
        pressedSu = StickyConfig.SQUEEZER_IMPACT * speed;
        pressedAt = level.getGameTime();
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putBoolean("Pressing", pressing);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        pressing = view.getBooleanOr("Pressing", false);
        // as before it was saved, until its network has a say
        if (!clientPacket)
            wantPress = pressing;
    }
}
