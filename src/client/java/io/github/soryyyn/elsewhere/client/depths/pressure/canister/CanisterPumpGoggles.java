package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Goggles on a Canister Pump: whether it fills or empties canisters, and the VU of the one it grips. */
public class CanisterPumpGoggles extends TooltipBehaviour<CanisterPumpBlockEntity> implements IHaveGoggleInformation {
    public CanisterPumpGoggles(CanisterPumpBlockEntity pump) {
        super(pump);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        CondenserGoggles.lang().translate("goggles.canister_pump." + blockEntity.work().name().toLowerCase(Locale.ROOT)).forGoggles(tooltip, 1);
        if (blockEntity.grips())
            CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vu())).forGoggles(tooltip, 1);
        return true;
    }
}
