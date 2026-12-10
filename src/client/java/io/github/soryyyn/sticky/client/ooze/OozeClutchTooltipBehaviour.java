package io.github.soryyyn.sticky.client.ooze;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.ooze.OozeClutchBlock;
import io.github.soryyyn.sticky.ooze.OozeClutchBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Goggles on an Ooze Clutch: its doses, the redstone on it, and how much of the speed gets through. */
public class OozeClutchTooltipBehaviour extends KineticTooltipBehaviour<OozeClutchBlockEntity> {
    public OozeClutchTooltipBehaviour(OozeClutchBlockEntity clutch) {
        super(clutch);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        BlockState state = blockEntity.getBlockState();
        lang().translate("goggles.ooze_clutch").forGoggles(tooltip);
        lang().translate("goggles.ooze_clutch.doses", state.getValue(OozeClutchBlock.DOSES), OozeClutchBlock.MAX_DOSES)
            .style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        int power = state.getValue(OozeClutchBlock.POWER);
        if (power > 0)
            lang().translate("goggles.ooze_clutch.redstone", power).style(ChatFormatting.RED).forGoggles(tooltip, 1);
        lang().translate("goggles.ooze_clutch.passes", Math.round(OozeClutchBlock.speedFactor(state) * 100))
            .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
