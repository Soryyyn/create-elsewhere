package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Goggles on a vacuum line: how hard what its run joins pulls, in atm. Nothing while it joins nothing. */
public class LineGoggles extends TooltipBehaviour<VacuumLineBlockEntity> implements IHaveGoggleInformation {
    public LineGoggles(VacuumLineBlockEntity pipe) {
        super(pipe);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        Level level = blockEntity.getLevel();
        if (level == null)
            return false;
        LineRun run = LineRun.of(level, blockEntity.getBlockPos());
        if (run.holders().isEmpty())
            return false;
        LangBuilder lang = new LangBuilder(CreateElsewhere.ID);
        lang.add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        new LangBuilder(CreateElsewhere.ID).translate("goggles.pressure", PressureHolder.shown(run.atm(level))).forGoggles(tooltip, 1);
        return true;
    }
}
