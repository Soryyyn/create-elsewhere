package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.VacuumGoggles;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Goggles on a Canister Pump: what the canister in it holds, and why nothing goes in. */
public class CanisterPumpGoggles extends TooltipBehaviour<CanisterPumpBlockEntity> implements IHaveGoggleInformation {
    public CanisterPumpGoggles(CanisterPumpBlockEntity pump) {
        super(pump);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        if (!blockEntity.isFed())
            CondenserGoggles.lang().translate("goggles.canister_pump.no_pump").forGoggles(tooltip, 1);
        ItemStack canister = blockEntity.canister();
        if (!canister.isEmpty())
            VacuumGoggles.stored(tooltip, VacuumCanisterItem.strengths(canister), VacuumCanisterItem.full(canister));
        if (blockEntity.refuses())
            VacuumGoggles.missing(tooltip, "goggles.canister_pump.other");
        return true;
    }
}
