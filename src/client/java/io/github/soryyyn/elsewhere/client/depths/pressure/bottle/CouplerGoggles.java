package io.github.soryyyn.elsewhere.client.depths.pressure.bottle;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumCouplerBlockEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Goggles on a Vacuum Coupler: whether it fills or empties bottles, and the VU of the one it grips. */
public class CouplerGoggles extends TooltipBehaviour<VacuumCouplerBlockEntity> implements IHaveGoggleInformation {
    public CouplerGoggles(VacuumCouplerBlockEntity coupler) {
        super(coupler);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        CondenserGoggles.lang().translate("goggles.vacuum_coupler." + blockEntity.work().name().toLowerCase(Locale.ROOT)).forGoggles(tooltip, 1);
        if (blockEntity.grips())
            CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vu())).forGoggles(tooltip, 1);
        return true;
    }
}
