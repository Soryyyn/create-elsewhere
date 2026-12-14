package io.github.soryyyn.elsewhere.client.droneport;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportInventory;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a port: its address, network, whether it is closed, drones home and out, wax and modules. */
public class DroneportTooltipBehaviour extends TooltipBehaviour<DroneportBlockEntity> implements IHaveGoggleInformation {
    public DroneportTooltipBehaviour(DroneportBlockEntity be) {
        super(be);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        DroneportBlockEntity port = blockEntity;
        lang().translate("goggles.port").forGoggles(tooltip);
        String address = port.ownAddress();
        if (!address.isEmpty())
            lang().translate("goggles.address", address).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        else
            lang().translate("goggles.no_address").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        lang().translate(port.network() != null ? "goggles.network" : "goggles.no_network")
            .style(port.network() != null ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        if (port.hatchBlocked())
            lang().translate("goggles.hatch_blocked").style(ChatFormatting.RED).forGoggles(tooltip, 1);
        else if (port.powered())
            lang().translate("goggles.closed").style(ChatFormatting.RED).forGoggles(tooltip, 1);
        lang().translate("goggles.drones", port.drones(), DroneportInventory.DRONE_SLOTS).style(ChatFormatting.GRAY)
            .forGoggles(tooltip, 1);
        if (port.dronesOut() > 0)
            lang().translate("goggles.drones_out", port.dronesOut()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        lang().translate("goggles.wax", port.wax().millibuckets(), port.wax().capacityMillibuckets())
            .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        for (PortModule module : PortModule.values())
            if (port.has(module))
                lang().add(module.displayName().copy()).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (port.drones() == 0 && port.dronesOut() == 0)
            lang().translate("goggles.no_drones").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        return true;
    }
}
