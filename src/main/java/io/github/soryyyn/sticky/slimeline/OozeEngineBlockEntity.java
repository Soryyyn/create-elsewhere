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
 * Turns what its {@link SlimeNetwork} offers into rotation, at the speed set on it (scroll, like Create's Creative
 * Motor). It sits on a Slime Accumulator or a Slimeline Pylon. It gives up to {@link StickyConfig#OOZE_ENGINE_MAX_SU},
 * sharing what the network offers with the other engines on it, less what the hose loses on the way; it takes from the
 * network as much as its kinetic network uses of that.
 */
public class OozeEngineBlockEntity extends GeneratingKineticBlockEntity {
    public static final int DEFAULT_SPEED = 32;
    public static final int MAX_SPEED = 256;

    public ServerScrollValueBehaviour generatedSpeed;
    /** On an accumulator or a pylon: only then is it a source. */
    private boolean attached;
    /** The capacity it gives the network, per RPM (the network multiplies it by the speed). */
    private float capacityPerRpm;
    /** What its Slimeline network offers it, in SU, and how many engines share the network. */
    private double budget;
    private int sharedBy;
    private double usedSu;
    private long usedAt = -1;

    public OozeEngineBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.OOZE_ENGINE, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        generatedSpeed = new ServerKineticScrollValueBehaviour(this);
        generatedSpeed.between(-MAX_SPEED, MAX_SPEED);
        generatedSpeed.setValue(DEFAULT_SPEED);
        generatedSpeed.withCallback(i -> updateCapacity(node() != null, true));
        behaviours.add(generatedSpeed);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed())
            updateGeneratedRotation();
        SlimeNetworks.changed(level);
    }

    /** The accumulator it sits on (its controller), or null. */
    public @Nullable SlimeAccumulatorBlockEntity accumulator() {
        return SlimeAccumulatorBlockEntity.behind(level, worldPosition,
            getBlockState().getValue(OozeEngineBlock.FACING));
    }

    /** The block it sits on. */
    public BlockPos behind() {
        return worldPosition.relative(getBlockState().getValue(OozeEngineBlock.FACING).getOpposite());
    }

    /** Whether it sits on a Slimeline Pylon. */
    public boolean onPylon() {
        return level.getBlockEntity(behind()) instanceof SlimelinePylonBlockEntity;
    }

    /** The engines on its Slimeline network, itself among them. */
    public int sharedBy() {
        return sharedBy;
    }

    private @Nullable BlockPos node() {
        return SlimeNetworks.nodeAt(level, behind());
    }

    /** What its kinetic network used of it this tick ({@code now}), in SU. */
    double usedAt(long now) {
        return usedAt == now ? usedSu : 0;
    }

    /** Its network's offer for next tick. */
    void offer(double su, int engines) {
        if (engines != sharedBy) {
            sharedBy = engines;
            sendData();
        }
        budget = su;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        SlimeNetworks.changed(level);
    }

    @Override
    public float getGeneratedSpeed() {
        // with nothing to give it stands still, so parts that take no stress do not run for free
        if (!attached || capacityPerRpm <= 0)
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
        BlockPos node = node();
        SlimeNetwork network = node == null ? null : SlimeNetworks.at(level, node);
        updateCapacity(network != null, false);
        if (network == null || isOverStressed() || getSpeed() == 0 || capacity <= 0)
            return;
        // its part of what the kinetic network uses: the network's stress, shared by the sources' capacities
        usedSu = stress * givenSu() / capacity;
        usedAt = level.getGameTime();
    }

    /** Works out what it can give and tells the kinetic network when that changed (or the speed was set). */
    private void updateCapacity(boolean nowAttached, boolean speedSet) {
        if (level == null || level.isClientSide())
            return;
        double su = nowAttached ? budget : 0;
        float perRpm = (float) (su / Math.max(1, Math.abs(generatedSpeed.getValue())));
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
        view.putDouble("Budget", budget);
        if (clientPacket)
            view.putInt("SharedBy", sharedBy);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        attached = view.getBooleanOr("Attached", false);
        capacityPerRpm = view.getFloatOr("CapacityPerRpm", 0);
        budget = view.getDoubleOr("Budget", 0);
        if (clientPacket)
            sharedBy = view.getIntOr("SharedBy", 0);
    }
}
