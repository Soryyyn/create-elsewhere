package io.github.soryyyn.elsewhere.client.siphon;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity.Status;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a Gloam Siphon: the liquid in it, how many others it reaches, and why it waits. */
public class GloamSiphonTooltipBehaviour extends TooltipBehaviour<GloamSiphonBlockEntity>
    implements IHaveGoggleInformation {
    public GloamSiphonTooltipBehaviour(GloamSiphonBlockEntity siphon) {
        super(siphon);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GloamSiphonBlockEntity siphon = blockEntity;
        List<Component> lines = new ArrayList<>();
        FluidStack liquid = siphon.tank().getFluid();
        if (!liquid.isEmpty())
            CreateLang.fluidName(liquid).space().add(CreateLang.number(siphon.tank().millibuckets()))
                .add(CreateLang.translate("generic.unit.millibuckets")).forGoggles(lines, 1);
        if (siphon.status().works() && siphon.direction().sends())
            if (siphon.receivers() == 1)
                lang().translate("goggles.siphon.reaches.one").forGoggles(lines, 1);
            else
                lang().translate("goggles.siphon.reaches", siphon.receivers()).forGoggles(lines, 1);
        if (siphon.status() != Status.IDLE && siphon.status() != Status.FLOWING)
            lang().add(SiphonNames.status(siphon.status())).forGoggles(lines, 1);
        if (lines.isEmpty())
            return false;
        lang().translate("goggles.siphon").forGoggles(tooltip);
        tooltip.addAll(lines);
        return true;
    }
}
