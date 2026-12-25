package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a vacuum regulator: how hard what is at its front pulls, and what comes in when that is too weak for what it is set to. */
public class RegulatorGoggles extends TooltipBehaviour<VacuumRegulatorBlockEntity> implements IHaveGoggleInformation {
    /** As {@link PressureHolder#reaches} has it: what goggles would show as the same. */
    private static final float SAME = 0.05F;

    public RegulatorGoggles(VacuumRegulatorBlockEntity regulator) {
        super(regulator);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        new LangBuilder(CreateElsewhere.ID).add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        new LangBuilder(CreateElsewhere.ID).translate("goggles.pressure", PressureHolder.shown(blockEntity.goesOut())).forGoggles(tooltip, 1);
        float wanted = blockEntity.set() - SAME;
        if (blockEntity.comesIn() < wanted && (blockEntity.goesOut() < wanted || blockEntity.comesIn() < SAME))
            new LangBuilder(CreateElsewhere.ID).translate("goggles.vacuum_regulator.weak", PressureHolder.shown(blockEntity.comesIn()))
                .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
