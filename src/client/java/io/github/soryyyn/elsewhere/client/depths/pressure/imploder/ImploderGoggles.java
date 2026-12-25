package io.github.soryyyn.elsewhere.client.depths.pressure.imploder;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.ImploderBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on an Imploder: its name, the pressure in it, its matter, and the first thing that keeps a package from going or coming. */
public class ImploderGoggles extends TooltipBehaviour<ImploderBlockEntity> implements IHaveGoggleInformation {
    public ImploderGoggles(ImploderBlockEntity imploder) {
        super(imploder);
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
            lang().translate("goggles.imploder.matter", blockEntity.pieces()).forGoggles(tooltip, 1);
        if (blockEntity.act() != null)
            return true;
        if (blockEntity.belt() == null)
            missing(tooltip, "goggles.imploder.no_belt");
        else if (!blockEntity.reaches(Pressure.DEEPEST))
            missing(tooltip, "goggles.imploder.no_pressure");
        else if (blockEntity.waits())
            missing(tooltip, "goggles.imploder.waits", blockEntity.stopped());
        else if (blockEntity.pieces() == 0 && !name.isEmpty())
            missing(tooltip, "goggles.imploder.no_matter");
        return true;
    }

    private static void missing(List<Component> tooltip, String what, Object... with) {
        lang().translate(what, with).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
    }
}
