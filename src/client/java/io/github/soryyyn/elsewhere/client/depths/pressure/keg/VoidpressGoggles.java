package io.github.soryyyn.elsewhere.client.depths.pressure.keg;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.keg.VoidpressBlockEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Goggles on a Voidpress: whether it fills or empties kegs, and the VU of the one it grips. */
public class VoidpressGoggles extends TooltipBehaviour<VoidpressBlockEntity> implements IHaveGoggleInformation {
    public VoidpressGoggles(VoidpressBlockEntity press) {
        super(press);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        CondenserGoggles.lang().translate("goggles.voidpress." + blockEntity.work().name().toLowerCase(Locale.ROOT)).forGoggles(tooltip, 1);
        if (blockEntity.grips())
            CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.vu())).forGoggles(tooltip, 1);
        return true;
    }
}
