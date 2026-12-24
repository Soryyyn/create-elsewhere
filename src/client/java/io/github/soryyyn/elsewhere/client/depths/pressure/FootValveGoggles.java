package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Foot Valve: the atm it pulls. */
public class FootValveGoggles extends TooltipBehaviour<FootValveBlockEntity> implements IHaveGoggleInformation {
    public FootValveGoggles(FootValveBlockEntity valve) {
        super(valve);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        new LangBuilder(CreateElsewhere.ID).add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        new LangBuilder(CreateElsewhere.ID).translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        return true;
    }
}
