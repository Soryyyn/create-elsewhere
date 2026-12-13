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
 * Charges the Slime Accumulator it sits on: a load of {@link StickyConfig#SQUEEZER_IMPACT} SU per RPM on its network,
 * all of which goes into the accumulator. Once that is full it lets go (no load) until it has
 * {@link #RESUME_BELOW} of it again, so it doesn't flick on and off while engines draw a little.
 */
public class SqueezerBlockEntity extends KineticBlockEntity {
    public static final double RESUME_BELOW = 0.95;

    private boolean pressing;

    public SqueezerBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SQUEEZER, pos, state);
    }

    /** Whether it presses now: on an accumulator with room. */
    public boolean pressing() {
        return pressing;
    }

    /** The accumulator it sits on (its controller), or null. */
    public @Nullable SlimeAccumulatorBlockEntity accumulator() {
        return SlimeAccumulatorBlockEntity.behind(level, worldPosition,
            getBlockState().getValue(SqueezerBlock.FACING));
    }

    @Override
    public float calculateStressApplied() {
        float impact = pressing ? (float) StickyConfig.SQUEEZER_IMPACT : 0;
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        SlimeAccumulatorBlockEntity accumulator = accumulator();
        boolean press = accumulator != null
            && (pressing ? !accumulator.full() : accumulator.fill() < RESUME_BELOW);
        if (press != pressing) {
            pressing = press;
            if (hasNetwork())
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            setChanged();
            sendData();
        }
        float speed = Math.abs(getSpeed());
        if (pressing && speed > 0)
            accumulator.charge(StickyConfig.SQUEEZER_IMPACT * speed);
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
    }
}
