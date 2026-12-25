package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Vacuum Canister: how hard it pulls, in VU. */
public class CanisterGoggles extends TooltipBehaviour<VacuumCanisterBlockEntity> implements IHaveGoggleInformation {
    public CanisterGoggles(VacuumCanisterBlockEntity canister) {
        super(canister);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vu())).forGoggles(tooltip, 1);
        return true;
    }
}
