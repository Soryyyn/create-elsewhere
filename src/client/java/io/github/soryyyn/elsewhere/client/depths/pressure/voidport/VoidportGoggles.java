package io.github.soryyyn.elsewhere.client.depths.pressure.voidport;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Voidport: its name, the pressure in it, its matter, and the first thing that keeps a package from going or coming. */
public class VoidportGoggles extends TooltipBehaviour<VoidportBlockEntity> implements IHaveGoggleInformation {
    public VoidportGoggles(VoidportBlockEntity voidport) {
        super(voidport);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        String name = blockEntity.name();
        lang().add(name.isEmpty() ? blockEntity.getBlockState().getBlock().getName() : Component.literal(name)).text(":").forGoggles(tooltip);
        lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vu())).forGoggles(tooltip, 1);
        if (blockEntity.pieces() > 0)
            lang().translate("goggles.voidport.matter", blockEntity.pieces()).forGoggles(tooltip, 1);
        if (blockEntity.act() != null)
            return true;
        if (blockEntity.belt() == null)
            missing(tooltip, "goggles.voidport.no_belt");
        else if (!blockEntity.reaches(Pressure.DEEPEST))
            missing(tooltip, "goggles.voidport.no_pressure");
        else if (blockEntity.waits())
            missing(tooltip, "goggles.voidport.waits", blockEntity.stopped());
        else if (blockEntity.pieces() == 0 && !name.isEmpty())
            missing(tooltip, "goggles.voidport.no_matter");
        return true;
    }

    private static void missing(List<Component> tooltip, String what, Object... with) {
        lang().translate(what, with).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
    }
}
