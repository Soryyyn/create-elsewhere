package io.github.soryyyn.sticky.client.heat;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.heat.HeatPipeBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Heat Pipe: its network's load and heat. */
public class HeatPipeTooltipBehaviour extends TooltipBehaviour<HeatPipeBlockEntity> implements IHaveGoggleInformation {
    public HeatPipeTooltipBehaviour(HeatPipeBlockEntity pipe) {
        super(pipe);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        new LangBuilder(CreateSticky.ID).translate("goggles.heat").forGoggles(tooltip);
        HeatNetworkGoggles.add(tooltip, blockEntity.summary());
        return true;
    }
}
