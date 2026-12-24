package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Vacuum Tank: how hard it pulls, in atm, and how big it is once it is more than one block. */
public class TankGoggles extends TooltipBehaviour<VacuumTankBlockEntity> implements IHaveGoggleInformation {
    public TankGoggles(VacuumTankBlockEntity tank) {
        super(tank);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        LangBuilder lang = new LangBuilder(CreateElsewhere.ID);
        lang.add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        new LangBuilder(CreateElsewhere.ID).translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        VacuumTankBlockEntity tank = blockEntity.getControllerBE();
        if (tank != null && tank.blocks() > 1)
            new LangBuilder(CreateElsewhere.ID).translate("goggles.vacuum_tank.size", tank.getWidth(), tank.getWidth(), tank.getHeight())
                .forGoggles(tooltip, 1);
        return true;
    }
}
