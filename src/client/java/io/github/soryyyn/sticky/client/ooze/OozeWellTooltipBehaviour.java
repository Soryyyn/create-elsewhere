package io.github.soryyyn.sticky.client.ooze;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.ooze.OozeSource;
import io.github.soryyyn.sticky.ooze.OozeWellBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;

/** Goggles on an Ooze Well: what it pumps and how fast, or why it doesn't; its stress; what its tank holds. */
public class OozeWellTooltipBehaviour extends KineticTooltipBehaviour<OozeWellBlockEntity> {
    public OozeWellTooltipBehaviour(OozeWellBlockEntity well) {
        super(well);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().translate("goggles.ooze_well").forGoggles(tooltip);
        Fluid fluid = blockEntity.source().fluid();
        if (fluid == null)
            lang().translate("goggles.ooze_well.nothing").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        else if (blockEntity.getSpeed() == 0)
            lang().translate("goggles.ooze_well.still", fluid.defaultFluidState().createLegacyBlock().getBlock()
                .getName()).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        else
            lang().translate("goggles.ooze_well.pumping", Math.round(blockEntity.rate()), fluid.defaultFluidState()
                .createLegacyBlock().getBlock().getName()).style(blockEntity.source() == OozeSource.SLIME
                ? ChatFormatting.GREEN : ChatFormatting.GOLD).forGoggles(tooltip, 1);
        if (fluid != null && blockEntity.getSpeed() != 0 && blockEntity.share() < 0.995f)
            lang().translate("goggles.ooze_well.shared", Math.round(blockEntity.share() * 100))
                .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        containedFluidTooltip(tooltip, isPlayerSneaking, blockEntity.tank);
        return true;
    }
}
