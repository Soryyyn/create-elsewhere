package io.github.soryyyn.elsewhere.client.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.pressure.LinePiece;
import io.github.soryyyn.elsewhere.pressure.LineRun;
import io.github.soryyyn.elsewhere.pressure.VacuumGaugeBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Goggles on a vacuum line: the vacuum of what its run joins. Nothing while there is nothing to tell. A gauge in the line tells the
 * same, and also when there is no vacuum.
 */
public class LineGoggles extends TooltipBehaviour<SmartBlockEntity> implements IHaveGoggleInformation {
    private static final int WALKS = 10;
    private LineRun run = LineRun.NONE;
    private long walked = -WALKS;

    public <T extends SmartBlockEntity & LinePiece> LineGoggles(T piece) {
        super(piece);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        Level level = blockEntity.getLevel();
        if (level == null)
            return false;
        if (Math.abs(level.getGameTime() - walked) >= WALKS) {
            run = LineRun.of(level, blockEntity.getBlockPos());
            walked = level.getGameTime();
        }
        boolean holds = run.holds(level);
        VacuumGaugeBlockEntity gauge = blockEntity instanceof VacuumGaugeBlockEntity looked ? looked : null;
        if (!holds && gauge == null)
            return false;
        lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        if (holds)
            VacuumGoggles.stored(tooltip, run.strengths(level), run.full(level));
        else if (gauge != null)
            VacuumGoggles.strength(tooltip, gauge.strength());
        return true;
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }
}
