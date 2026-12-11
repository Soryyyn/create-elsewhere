package io.github.soryyyn.sticky.client.ooze;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.ooze.CloningChamberBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Cloning Chamber: its mob, its ooze, and how the copy is coming along (or what it waits for). */
public class CloningChamberTooltipBehaviour extends KineticTooltipBehaviour<CloningChamberBlockEntity> {
    public CloningChamberTooltipBehaviour(CloningChamberBlockEntity chamber) {
        super(chamber);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CloningChamberBlockEntity chamber = blockEntity;
        lang().translate("goggles.cloning_chamber").forGoggles(tooltip);
        if (chamber.mob() == null) {
            lang().translate("goggles.cloning_chamber.no_mob").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        } else {
            lang().translate("goggles.cloning_chamber.mob", chamber.mob().getDescription())
                .style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
            lang().translate("goggles.cloning_chamber.ooze", chamber.tank().millibuckets(),
                CloningChamberBlockEntity.CAPACITY_MB).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            CloningChamberBlockEntity.Status status = chamber.status();
            if (status == CloningChamberBlockEntity.Status.GROWING)
                lang().translate("goggles.cloning_chamber.growing", chamber.batch(),
                    Math.round(chamber.progress() * 100), Math.max(0, chamber.secondsLeft()))
                    .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            else if (status == CloningChamberBlockEntity.Status.BUBBLING)
                lang().translate("goggles.cloning_chamber.bubbling").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            else if (status == CloningChamberBlockEntity.Status.NO_OOZE)
                lang().translate("goggles.cloning_chamber.no_ooze", chamber.oozeNeeded(), chamber.batch())
                    .style(ChatFormatting.RED).forGoggles(tooltip, 1);
            else
                lang().translate("goggles.cloning_chamber." + status.name().toLowerCase(java.util.Locale.ROOT),
                    CloningChamberBlockEntity.MAX_NEARBY).style(ChatFormatting.RED).forGoggles(tooltip, 1);
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
