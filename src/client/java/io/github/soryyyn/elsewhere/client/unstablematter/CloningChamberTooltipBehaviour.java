package io.github.soryyyn.elsewhere.client.unstablematter;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Cloning Chamber: its mob, its Unstable Matter, and how the copy is coming along (or what it waits for). */
public class CloningChamberTooltipBehaviour extends TooltipBehaviour<CloningChamberBlockEntity>
    implements IHaveGoggleInformation {
    public CloningChamberTooltipBehaviour(CloningChamberBlockEntity chamber) {
        super(chamber);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CloningChamberBlockEntity chamber = blockEntity;
        lang().translate("goggles.cloning_chamber").forGoggles(tooltip);
        if (chamber.mob() == null) {
            lang().translate("goggles.cloning_chamber.no_mob").forGoggles(tooltip, 1);
        } else {
            lang().translate("goggles.cloning_chamber.mob", chamber.mob().getDescription()).forGoggles(tooltip, 1);
            lang().translate("goggles.cloning_chamber.unstable_matter", chamber.tank().millibuckets(),
                CloningChamberBlockEntity.CAPACITY_MB).forGoggles(tooltip, 1);
            CloningChamberBlockEntity.Status status = chamber.status();
            if (status == CloningChamberBlockEntity.Status.GROWING)
                lang().translate("goggles.cloning_chamber.growing", chamber.secondsLeft()).forGoggles(tooltip, 1);
            else if (status == CloningChamberBlockEntity.Status.BUBBLING)
                lang().translate("goggles.cloning_chamber.bubbling").forGoggles(tooltip, 1);
            else if (status == CloningChamberBlockEntity.Status.NO_UNSTABLE_MATTER)
                lang().translate("goggles.cloning_chamber.no_unstable_matter", chamber.unstableMatterNeeded(), chamber.batch())
                    .style(ChatFormatting.RED).forGoggles(tooltip, 1);
            else
                lang().translate("goggles.cloning_chamber." + status.name().toLowerCase(java.util.Locale.ROOT),
                    CloningChamberBlockEntity.MAX_NEARBY).style(ChatFormatting.RED).forGoggles(tooltip, 1);
        }
        return true;
    }
}
