package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Weight;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on an Intake: how hard it pulls, the heaviest it draws in, and whether there is no room for that behind it. */
public class IntakeGoggles extends TooltipBehaviour<IntakeBlockEntity> implements IHaveGoggleInformation {
    public IntakeGoggles(IntakeBlockEntity intake) {
        super(intake);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vessel().atm())).forGoggles(tooltip, 1);
        Weight heaviest = Weight.heaviest(blockEntity.pulls());
        if (heaviest != null)
            lang().translate("goggles.intake.draws." + heaviest.name().toLowerCase(Locale.ROOT)).forGoggles(tooltip, 1);
        if (blockEntity.isFull())
            lang().translate("goggles.intake.full").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
