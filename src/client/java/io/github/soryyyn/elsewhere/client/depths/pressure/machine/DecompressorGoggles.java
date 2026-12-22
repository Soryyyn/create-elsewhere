package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a Decompressor: its pressure, and what stops it, if anything. */
public class DecompressorGoggles extends TooltipBehaviour<DecompressorBlockEntity> implements IHaveGoggleInformation {
    public DecompressorGoggles(DecompressorBlockEntity decompressor) {
        super(decompressor);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        String missing = blockEntity.basin() == null ? "no_basin" : blockEntity.pulls() ? null : "no_pressure";
        if (missing != null)
            CondenserGoggles.lang().translate("goggles.decompressor." + missing).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
