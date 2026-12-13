package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerKineticScrollValueBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Turns the charge of the Slime Accumulator it sits on into rotation, at the speed set on it (scroll, like Create's
 * Creative Motor). It gives up to {@link StickyConfig#OOZE_ENGINE_MAX_SU}, shared with the other engines on the
 * accumulator out of its output, and draws from the accumulator as much as its network uses of that. Run empty, the
 * accumulator gives only what its Squeezers bring in, until it has charged a little again.
 */
public class OozeEngineBlockEntity extends GeneratingKineticBlockEntity {
    public static final int DEFAULT_SPEED = 32;
    public static final int MAX_SPEED = 256;

    public ServerScrollValueBehaviour generatedSpeed;
    /** On an accumulator: only then is it a source. */
    private boolean attached;
    /** The capacity it gives the network, per RPM (the network multiplies it by the speed). */
    private float capacityPerRpm;

    public OozeEngineBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.OOZE_ENGINE, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        generatedSpeed = new ServerKineticScrollValueBehaviour(this);
        generatedSpeed.between(-MAX_SPEED, MAX_SPEED);
        generatedSpeed.setValue(DEFAULT_SPEED);
        generatedSpeed.withCallback(i -> updateCapacity(accumulator(), true));
        behaviours.add(generatedSpeed);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed())
            updateGeneratedRotation();
    }

    /** The accumulator it sits on (its controller), or null. */
    public @Nullable SlimeAccumulatorBlockEntity accumulator() {
        return SlimeAccumulatorBlockEntity.behind(level, worldPosition,
            getBlockState().getValue(OozeEngineBlock.FACING));
    }

    @Override
    public float getGeneratedSpeed() {
        if (!attached)
            return 0;
        return convertToDirection(generatedSpeed.getValue(), getBlockState().getValue(OozeEngineBlock.FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = capacityPerRpm;
        return capacityPerRpm;
    }

    /** What it gives now, in SU. */
    public double givenSu() {
        return capacityPerRpm * Math.abs(generatedSpeed.getValue());
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        SlimeAccumulatorBlockEntity accumulator = accumulator();
        if (accumulator != null)
            accumulator.countEngine();
        updateCapacity(accumulator, false);
        if (accumulator == null || isOverStressed() || getSpeed() == 0 || capacity <= 0)
            return;
        // its part of what the network uses: the network's stress, shared by the sources' capacities
        double used = stress * givenSu() / capacity;
        accumulator.draw(used);
    }

    /** Works out what it can give and tells the network when that changed (or the speed was set). */
    private void updateCapacity(@Nullable SlimeAccumulatorBlockEntity accumulator, boolean speedSet) {
        if (level == null || level.isClientSide())
            return;
        double su = 0;
        if (accumulator != null) {
            int engines = Math.max(1, accumulator.engines());
            su = Math.min(StickyConfig.OOZE_ENGINE_MAX_SU, accumulator.maxOutput() / engines);
            if (accumulator.recharging())
                su = Math.min(su, accumulator.lastInput() / engines);
        }
        float perRpm = (float) (su / Math.max(1, Math.abs(generatedSpeed.getValue())));
        boolean nowAttached = accumulator != null;
        if (!speedSet && nowAttached == attached && Mth.equal(perRpm, capacityPerRpm))
            return;
        attached = nowAttached;
        capacityPerRpm = perRpm;
        updateGeneratedRotation();
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putBoolean("Attached", attached);
        view.putFloat("CapacityPerRpm", capacityPerRpm);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        attached = view.getBooleanOr("Attached", false);
        capacityPerRpm = view.getFloatOr("CapacityPerRpm", 0);
    }
}
