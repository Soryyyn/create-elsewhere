package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.VacuumGoggles;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Vacuum Canister: what it holds. */
public class CanisterGoggles extends TooltipBehaviour<VacuumCanisterBlockEntity> implements IHaveGoggleInformation {
    public CanisterGoggles(VacuumCanisterBlockEntity canister) {
        super(canister);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        VacuumGoggles.stored(tooltip, blockEntity);
        return true;
    }
}
