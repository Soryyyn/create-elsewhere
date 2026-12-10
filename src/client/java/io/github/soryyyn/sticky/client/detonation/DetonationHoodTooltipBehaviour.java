package io.github.soryyyn.sticky.client.detonation;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.detonation.DetonationHoodBlockEntity;
import io.github.soryyyn.sticky.detonation.DetonationHoodBlockEntity.Status;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Detonation Hood: why it is or isn't blasting, then its stress. */
public class DetonationHoodTooltipBehaviour extends KineticTooltipBehaviour<DetonationHoodBlockEntity> {
    public DetonationHoodTooltipBehaviour(DetonationHoodBlockEntity hood) {
        super(hood);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().translate("goggles.detonation_hood").forGoggles(tooltip);
        Status status = blockEntity.status();
        ChatFormatting colour = switch (status) {
            case WORKING, LIT, READY -> ChatFormatting.GOLD;
            case NO_BASIN, NO_CUBE, STOPPED -> ChatFormatting.RED;
            default -> ChatFormatting.GRAY;
        };
        lang().translate("goggles.detonation_hood." + status.name().toLowerCase(Locale.ROOT)).style(colour)
            .forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
