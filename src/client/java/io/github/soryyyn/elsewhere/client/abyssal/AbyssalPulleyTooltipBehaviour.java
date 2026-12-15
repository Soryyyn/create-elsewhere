package io.github.soryyyn.elsewhere.client.abyssal;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity.Status;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on an Abyssal Pulley: how fast it draws Gloam, or why it doesn't, and its tank. */
public class AbyssalPulleyTooltipBehaviour extends KineticTooltipBehaviour<AbyssalPulleyBlockEntity> {
    public AbyssalPulleyTooltipBehaviour(AbyssalPulleyBlockEntity pulley) {
        super(pulley);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        AbyssalPulleyBlockEntity pulley = blockEntity;
        lang().translate("goggles.abyssal_pulley").forGoggles(tooltip);
        Status status = pulley.status();
        if (status == Status.DRAWING)
            lang().translate("goggles.abyssal_pulley.drawing", String.format(Locale.ROOT, "%.1f", pulley.rate()))
                .style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        else
            lang().translate("goggles.abyssal_pulley." + status.name().toLowerCase(Locale.ROOT))
                .style(status == Status.LOWERING || status == Status.RAISING ? ChatFormatting.GOLD : ChatFormatting.RED)
                .forGoggles(tooltip, 1);
        lang().translate("goggles.abyssal_pulley.tank", pulley.tank().millibuckets(),
            ElsewhereConfig.ABYSSAL_PULLEY_TANK_MB).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
