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

/** Goggles on a Gloam Siphon: whether it sends or receives, how many others it reaches, the liquid in it, and why it waits. */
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
        if (!siphon.sends())
            lang().add(SiphonNames.form(siphon)).forGoggles(lines, 1);
        else if (siphon.receivers() == 1)
            lang().translate("goggles.siphon.sends.one").forGoggles(lines, 1);
        else
            lang().translate("goggles.siphon.sends", siphon.receivers()).forGoggles(lines, 1);
        FluidStack liquid = siphon.tank().getFluid();
        if (!liquid.isEmpty())
            CreateLang.fluidName(liquid).space().add(CreateLang.number(siphon.tank().millibuckets()))
                .add(CreateLang.translate("generic.unit.millibuckets")).forGoggles(lines, 1);
        if (siphon.status() != Status.IDLE && siphon.status() != Status.FLOWING)
            lang().add(SiphonNames.status(siphon.status())).forGoggles(lines, 1);
        lang().translate("goggles.siphon").forGoggles(tooltip);
        tooltip.addAll(lines);
        return true;
    }
}
