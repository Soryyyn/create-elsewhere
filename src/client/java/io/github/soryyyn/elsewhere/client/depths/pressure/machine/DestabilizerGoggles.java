package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.VacuumGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DestabilizerBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Destabilizer: its vacuum, and what stops it, if anything. */
public class DestabilizerGoggles extends TooltipBehaviour<DestabilizerBlockEntity> implements IHaveGoggleInformation {
    public DestabilizerGoggles(DestabilizerBlockEntity destabilizer) {
        super(destabilizer);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        VacuumGoggles.held(tooltip, blockEntity, blockEntity.pulls());
        if (blockEntity.basin() == null)
            VacuumGoggles.missing(tooltip, "goggles.destabilizer.no_basin");
        else if (!blockEntity.pulls())
            VacuumGoggles.needs(tooltip, blockEntity, blockEntity.wrong());
        return true;
    }
}
