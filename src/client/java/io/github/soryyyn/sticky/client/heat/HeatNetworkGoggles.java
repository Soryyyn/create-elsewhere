package io.github.soryyyn.sticky.client.heat;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.heat.HeatSummary;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** A heat network's goggle lines: its load ("Heat 7 / 8") and how hot it is, or why it is cold. */
public final class HeatNetworkGoggles {
    private HeatNetworkGoggles() {
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    public static void add(List<Component> tooltip, HeatSummary network) {
        lang().translate("goggles.heat.load", network.load(), network.capacity())
            .style(network.overloaded() ? ChatFormatting.RED : ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (network.burners() == 0)
            lang().translate("goggles.heat.no_burner").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        else if (network.overloaded())
            lang().translate("goggles.heat.overloaded").style(ChatFormatting.RED).forGoggles(tooltip, 1);
        else if (network.load() == 0)
            lang().translate("goggles.heat.nothing").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        else if (network.level() == HeatLevel.SEETHING)
            lang().translate("goggles.heat.superheated").style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        else
            lang().translate("goggles.heat.heated").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
    }
}
