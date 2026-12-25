package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Canister Pump: the VU of the canister it grips, and whether anything pumps into its line. */
public class CanisterPumpGoggles extends TooltipBehaviour<CanisterPumpBlockEntity> implements IHaveGoggleInformation {
    public CanisterPumpGoggles(CanisterPumpBlockEntity pump) {
        super(pump);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        if (!blockEntity.isFed())
            CondenserGoggles.lang().translate("goggles.canister_pump.no_pump").forGoggles(tooltip, 1);
        if (blockEntity.grips())
            CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vu())).forGoggles(tooltip, 1);
        return true;
    }
}
