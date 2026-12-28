package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.GeneratingKineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on an Atmospheric Engine: how strong the vacuum of the holder it runs on is, then what it gives, as Create shows it for generators. */
public class EngineGoggles extends GeneratingKineticTooltipBehaviour<AtmosphericEngineBlockEntity> {
    public EngineGoggles(AtmosphericEngineBlockEntity engine) {
        super(engine);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        PressureHolder holder = blockEntity.holder();
        LangBuilder lang = new LangBuilder(CreateElsewhere.ID);
        lang.add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        VacuumGoggles.strength(tooltip, holder == null ? 0 : holder.strength());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
