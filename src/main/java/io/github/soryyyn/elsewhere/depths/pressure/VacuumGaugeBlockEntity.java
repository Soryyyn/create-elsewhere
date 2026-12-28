package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A vacuum gauge. It looks now and then how strong the vacuum in its run is, and tells its needle and comparators. */
public class VacuumGaugeBlockEntity extends SmartBlockEntity implements LinePiece {
    /** Ticks between two looks. */
    public static final int LOOKS = 10;
    private final Flows flows = new Flows(this);
    private int strength, looks;

    public VacuumGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_GAUGE_ENTITY, pos, state);
        setLazyTickRate(LOOKS - 1);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide())
            return;
        int strongest = LineRun.of(level, worldPosition).strongest(level);
        if (++looks % (Frost.STEP / LOOKS) == 0)
            Frost.settle(level, worldPosition, strongest);
        if (strongest == strength)
            return;
        strength = strongest;
        notifyUpdate();
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    /** How strong the vacuum in its run is, the strongest if there is more than one kind, 0 if there is none. */
    public int strength() {
        return strength;
    }

    @Override
    public Flows flows() {
        return flows;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putInt("Strength", strength);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        strength = view.getIntOr("Strength", 0);
    }
}
