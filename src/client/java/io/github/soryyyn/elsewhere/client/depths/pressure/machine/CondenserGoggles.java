package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.VacuumGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Liquid;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Condenser: the vacuum in it, the liquid in it and how strong a vacuum that makes, and what stops it, if anything but being full. */
public class CondenserGoggles extends TooltipBehaviour<CondenserBlockEntity> implements IHaveGoggleInformation {
    public CondenserGoggles(CondenserBlockEntity condenser) {
        super(condenser);
    }

    public static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        VacuumGoggles.stored(tooltip, blockEntity);
        Liquid liquid = blockEntity.liquid();
        if (liquid != null) {
            lang().translate("goggles.condenser.liquid", blockEntity.tank().getFluid().getName(), blockEntity.tank().millibuckets()).forGoggles(tooltip, 1);
            if (blockEntity.held().isEmpty())
                lang().translate("goggles.condenser.makes", liquid.strength).forGoggles(tooltip, 1);
            else if (!blockEntity.held().accepts(liquid.strength))
                lang().translate("goggles.condenser.waits", liquid.strength).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            if (blockEntity.heat() == 0)
                lang().translate("goggles.condenser.no_heat").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        }
        if (blockEntity.bottlesFull())
            lang().translate("goggles.condenser.bottles").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
