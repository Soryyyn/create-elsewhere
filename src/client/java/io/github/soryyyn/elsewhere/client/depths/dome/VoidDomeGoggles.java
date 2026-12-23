package io.github.soryyyn.elsewhere.client.depths.dome;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.dome.VoidDomeBlockEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Goggles on a Void Dome: how wide its bubble is, if it has one. */
public class VoidDomeGoggles extends KineticTooltipBehaviour<VoidDomeBlockEntity> {
    public VoidDomeGoggles(VoidDomeBlockEntity dome) {
        super(dome);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (blockEntity.radius() == 0)
            return super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        new LangBuilder(CreateElsewhere.ID).add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        new LangBuilder(CreateElsewhere.ID).translate("goggles.void_dome.radius", String.format(Locale.ROOT, "%.1f", blockEntity.radius()))
            .forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
