package io.github.soryyyn.sticky.client.duster;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.duster.PollenDusterBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Pollen Duster: its stress, then how much pollen it holds and how far it reaches. */
public class PollenDusterTooltip extends KineticTooltipBehaviour<PollenDusterBlockEntity> {
    public PollenDusterTooltip(PollenDusterBlockEntity be) {
        super(be);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        LangBuilder lang = new LangBuilder(CreateSticky.ID);
        lang.translate("goggles.duster").forGoggles(tooltip);
        int pollen = blockEntity.pollenCount();
        lang.translate("goggles.duster.pollen", pollen).style(pollen > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY)
            .forGoggles(tooltip, 1);
        if (blockEntity.getSpeed() != 0)
        {
            float seconds = PollenDusterBlockEntity.interval(blockEntity.getSpeed()) / 20f;
            new LangBuilder(CreateSticky.ID)
                .translate("goggles.duster.rate", String.format(java.util.Locale.ROOT, "%.1f", seconds))
                .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        }
        return true;
    }
}
