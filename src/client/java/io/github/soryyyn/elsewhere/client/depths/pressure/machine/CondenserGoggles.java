package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Condenser: the pressure in it, how far the potion in it is cooked while it cooks, and what stops it, if anything but being full. */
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
        lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vu())).forGoggles(tooltip, 1);
        if (!blockEntity.hasPotion())
            return true;
        if (blockEntity.heat() == 0)
            lang().translate("goggles.condenser.no_heat").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        else if (blockEntity.bottlesFull())
            lang().translate("goggles.condenser.bottles").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        else if (blockEntity.cooking())
            lang().translate("goggles.condenser.cooking", Math.round(blockEntity.progress() * 100)).forGoggles(tooltip, 1);
        return true;
    }
}
