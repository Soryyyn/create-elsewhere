package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VoidTapBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Goggles on a Void Tap: how strong its vacuum is, how much is left once more is drawn than it gets, and why it draws none. */
public class VoidTapGoggles extends TooltipBehaviour<VoidTapBlockEntity> implements IHaveGoggleInformation {
    public VoidTapGoggles(VoidTapBlockEntity tap) {
        super(tap);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        new LangBuilder(CreateElsewhere.ID).add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        if (!blockEntity.hangs())
            VacuumGoggles.missing(tooltip, blockEntity.getLevel().dimension() == Level.END ? "goggles.void_tap.blocked" : "goggles.void_tap.not_end");
        else if (PressureHolder.percent(blockEntity.full()) < 100)
            VacuumGoggles.stored(tooltip, blockEntity);
        else
            VacuumGoggles.strength(tooltip, blockEntity.strength());
        return true;
    }
}
