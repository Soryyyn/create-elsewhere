package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.LinePiece;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumGaugeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Goggles on a vacuum line: the vacuum of what its run joins. In the void also how far down it goes, which tells where a piece is
 * gone, and where it is about to cave in for want of a cable. Nothing while there is nothing to tell. A gauge in the line tells the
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
        Optional<BlockPos> weak = run.pipes().stream().filter(pos -> level.getBlockEntity(pos) instanceof VacuumLineBlockEntity line && line.strain() > 0).findFirst();
        boolean holds = run.holds(level);
        VacuumGaugeBlockEntity gauge = blockEntity instanceof VacuumGaugeBlockEntity looked ? looked : null;
        if (!holds && weak.isEmpty() && gauge == null)
            return false;
        lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        if (holds)
            VacuumGoggles.stored(tooltip, run.strengths(level), run.full(level));
        else if (gauge != null)
            VacuumGoggles.strength(tooltip, gauge.strength());
        if (Pressure.inVoid(level, run.lowest()))
            lang().translate("goggles.vacuum_line.depth", run.lowest()).forGoggles(tooltip, 1);
        weak.ifPresent(pos -> lang().translate("goggles.vacuum_line.weak", pos.getY()).style(ChatFormatting.RED).forGoggles(tooltip, 1));
        return true;
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }
}
