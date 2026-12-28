package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.VacuumGoggles;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterRackBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Canister Rack: what all the racks that touch hold, and how many of their canisters still hold something. */
public class CanisterRackGoggles extends TooltipBehaviour<CanisterRackBlockEntity> implements IHaveGoggleInformation {
    public CanisterRackGoggles(CanisterRackBlockEntity rack) {
        super(rack);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        int canisters = blockEntity.canisters();
        if (canisters == 0)
            CondenserGoggles.lang().translate("goggles.canister_rack.no_canister").forGoggles(tooltip, 1);
        else
            VacuumGoggles.stored(tooltip, blockEntity);
        if (canisters > 1)
            CondenserGoggles.lang().translate("goggles.canister_rack.left", blockEntity.left(), canisters).forGoggles(tooltip, 1);
        return true;
    }
}
