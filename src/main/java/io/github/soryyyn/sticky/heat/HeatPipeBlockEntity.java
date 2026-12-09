package io.github.soryyyn.sticky.heat;

import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A Heat Pipe: what its network is (for goggles), as {@link HeatNetworks} last worked it out. */
public class HeatPipeBlockEntity extends SmartBlockEntity {
    private HeatSummary summary = HeatSummary.EMPTY;

    public HeatPipeBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.HEAT_PIPE, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public void initialize() {
        super.initialize();
        // loaded again: its network's burners learn it is there
        if (level != null && !level.isClientSide())
            HeatNetworks.markDirty(level, worldPosition);
    }

    public HeatSummary summary() {
        return summary;
    }

    void setSummary(HeatSummary value) {
        if (value.equals(summary))
            return;
        summary = value;
        notifyUpdate();
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (clientPacket)
            summary.write(view.child("Network"));
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        if (clientPacket)
            summary = view.child("Network").map(HeatSummary::read).orElse(HeatSummary.EMPTY);
    }
}
