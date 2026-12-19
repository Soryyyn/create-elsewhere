package io.github.soryyyn.elsewhere.client.unmaker;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.unmaker.UnmakerBlockEntity;
import io.github.soryyyn.elsewhere.unmaker.UnmakerBlockEntity.Status;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on an Unmaker: what stops it, and its Gloam. */
public class UnmakerTooltipBehaviour extends KineticTooltipBehaviour<UnmakerBlockEntity> {
    public UnmakerTooltipBehaviour(UnmakerBlockEntity unmaker) {
        super(unmaker);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().translate("goggles.unmaker").forGoggles(tooltip);
        Status status = blockEntity.status();
        if (status != Status.WORKING && status != Status.EMPTY)
            lang().translate("goggles.unmaker." + status.name().toLowerCase(Locale.ROOT)).style(ChatFormatting.RED)
                .forGoggles(tooltip, 1);
        lang().translate("goggles.unmaker.gloam", blockEntity.tank().millibuckets(), ElsewhereConfig.UNMAKER_TANK_MB)
            .forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
