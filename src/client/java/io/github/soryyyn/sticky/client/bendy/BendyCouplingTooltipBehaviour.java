package io.github.soryyyn.sticky.client.bendy;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bendy.BendyCouplingBlockEntity;
import io.github.soryyyn.sticky.bendy.BendyShaftCable;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Bendy Shaft end: how far the cable bends and how fast it may turn before it tears; its stress. */
public class BendyCouplingTooltipBehaviour extends KineticTooltipBehaviour<BendyCouplingBlockEntity> {
    public BendyCouplingTooltipBehaviour(BendyCouplingBlockEntity coupling) {
        super(coupling);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        BendyShaftCable.Fit fit = blockEntity.fit();
        if (fit != null) {
            lang().translate("goggles.bendy_shaft").forGoggles(tooltip);
            int bend = Math.round(fit.bend());
            String length = fit.lengthText();
            if (fit.tears())
                lang().translate("goggles.bendy_shaft.tears", bend, length).style(ChatFormatting.RED)
                    .forGoggles(tooltip, 1);
            else if (fit.maxRpm() >= 256)
                lang().translate("goggles.bendy_shaft.free", bend, length).style(ChatFormatting.GREEN)
                    .forGoggles(tooltip, 1);
            else
                lang().translate("goggles.bendy_shaft.limited", bend, length, fit.maxRpm()).style(ChatFormatting.GOLD)
                    .forGoggles(tooltip, 1);
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
