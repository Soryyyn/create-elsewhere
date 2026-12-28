package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on a vacuum regulator: how strong what goes out is, and what comes in when that is weaker than what it is set to. */
public class RegulatorGoggles extends TooltipBehaviour<VacuumRegulatorBlockEntity> implements IHaveGoggleInformation {
    public RegulatorGoggles(VacuumRegulatorBlockEntity regulator) {
        super(regulator);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        new LangBuilder(CreateElsewhere.ID).add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        VacuumGoggles.strength(tooltip, blockEntity.goesOut());
        if (blockEntity.comesIn() != 0 && blockEntity.comesIn() < blockEntity.set())
            VacuumGoggles.missing(tooltip, "goggles.vacuum_regulator.weak", blockEntity.comesIn());
        return true;
    }
}
