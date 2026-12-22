package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.machine.BellJarBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Goggles on a Bell Jar: its pressure, pearls and Unstable Matter, and what stops it, if anything. */
public class BellJarGoggles extends TooltipBehaviour<BellJarBlockEntity> implements IHaveGoggleInformation {
    public BellJarGoggles(BellJarBlockEntity jar) {
        super(jar);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        if (blockEntity.pearlCount() > 0)
            CondenserGoggles.lang().translate("goggles.bell_jar.pearls", blockEntity.pearlCount()).forGoggles(tooltip, 1);
        if (blockEntity.matter().millibuckets() > 0)
            CondenserGoggles.lang().translate("goggles.bell_jar.unstable_matter", blockEntity.matter().millibuckets(), BellJarBlockEntity.TANK)
                .forGoggles(tooltip, 1);
        String missing = missing();
        if (missing != null)
            CondenserGoggles.lang().translate("goggles.bell_jar." + missing).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }

    /** What keeps it from boiling a pearl now, if anything. */
    private @Nullable String missing() {
        if (!blockEntity.boiling() && blockEntity.matter().room() < BellJarBlockEntity.YIELD)
            return "full";
        if (!blockEntity.boiling() && blockEntity.pearlCount() == 0)
            return "no_pearls";
        if (!blockEntity.pulls())
            return "no_pressure";
        return null;
    }
}
