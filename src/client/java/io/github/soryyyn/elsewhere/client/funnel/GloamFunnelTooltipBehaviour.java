package io.github.soryyyn.elsewhere.client.funnel;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlockEntity;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlockEntity.Status;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Gloam Funnel: whether it swallows or spits out, and why it waits. */
public class GloamFunnelTooltipBehaviour extends TooltipBehaviour<GloamFunnelBlockEntity>
    implements IHaveGoggleInformation {
    public GloamFunnelTooltipBehaviour(GloamFunnelBlockEntity funnel) {
        super(funnel);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().translate("goggles.funnel").forGoggles(tooltip);
        lang().translate("goggles.funnel." + (blockEntity.receives() ? "receives" : "sends"))
            .style(ChatFormatting.WHITE).forGoggles(tooltip, 1);
        Status status = blockEntity.status();
        if (status != Status.WORKING)
            lang().translate("goggles.funnel." + status.name().toLowerCase(Locale.ROOT)).style(ChatFormatting.RED)
                .forGoggles(tooltip, 1);
        return true;
    }
}
