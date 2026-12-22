package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a vacuum receiver: how hard its tank pulls, in atm, and how big the tank is once it is more than one block. */
public class ReceiverGoggles extends TooltipBehaviour<VacuumReceiverBlockEntity> implements IHaveGoggleInformation {
    public ReceiverGoggles(VacuumReceiverBlockEntity receiver) {
        super(receiver);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        LangBuilder lang = new LangBuilder(CreateElsewhere.ID);
        lang.add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        new LangBuilder(CreateElsewhere.ID).translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        VacuumReceiverBlockEntity tank = blockEntity.getControllerBE();
        if (tank != null && tank.blocks() > 1)
            new LangBuilder(CreateElsewhere.ID).translate("goggles.vacuum_receiver.size", tank.getWidth(), tank.getWidth(), tank.getHeight())
                .forGoggles(tooltip, 1);
        return true;
    }
}
