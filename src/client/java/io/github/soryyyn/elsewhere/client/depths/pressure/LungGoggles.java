package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Void Lung: the atm it pulls, and how strained it is, once it is. */
public class LungGoggles extends TooltipBehaviour<VoidLungBlockEntity> implements IHaveGoggleInformation {
    public LungGoggles(VoidLungBlockEntity lung) {
        super(lung);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        float strain = blockEntity.strain();
        if (strain > 0)
            lang().translate("goggles.void_lung.strain", Math.round(strain * 100))
                .style(strain >= 0.75F ? ChatFormatting.RED : ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
