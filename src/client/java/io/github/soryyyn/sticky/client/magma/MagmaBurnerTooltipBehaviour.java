package io.github.soryyyn.sticky.client.magma;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity;
import io.github.soryyyn.sticky.magma.MagmaBurnerMode;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Magma Burner: its mode, how hot it is and for how long, its Liquid Magma. */
public class MagmaBurnerTooltipBehaviour extends TooltipBehaviour<MagmaBurnerBlockEntity>
    implements IHaveGoggleInformation {
    public MagmaBurnerTooltipBehaviour(MagmaBurnerBlockEntity burner) {
        super(burner);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        MagmaBurnerBlockEntity burner = blockEntity;
        lang().translate("goggles.magma_burner").forGoggles(tooltip);
        if (burner.mode() == MagmaBurnerMode.DISPERSE) {
            lang().translate("goggles.magma_burner.disperse").style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            return true;
        }
        if (burner.superheat() > 0)
            lang().translate("goggles.magma_burner.superheated", seconds(burner.superheat()))
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (burner.burn() > 0)
            lang().translate("goggles.magma_burner.heated", seconds(burner.burn())).style(ChatFormatting.GOLD)
                .forGoggles(tooltip, 1);
        if (burner.heat() == 0)
            lang().translate("goggles.magma_burner.cold").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        else if (!burner.working())
            lang().translate(burner.network() != null ? "goggles.magma_burner.network_paused"
                : "goggles.magma_burner.paused").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        lang().translate("goggles.magma_burner.full", Math.round(burner.fill() * 100)).style(ChatFormatting.GRAY)
            .forGoggles(tooltip, 1);
        if (burner.network() != null) {
            lang().translate("goggles.heat").forGoggles(tooltip);
            io.github.soryyyn.sticky.client.heat.HeatNetworkGoggles.add(tooltip, burner.network());
        }
        return true;
    }

    private static int seconds(int ticks) {
        return (ticks + 19) / 20;
    }

}
