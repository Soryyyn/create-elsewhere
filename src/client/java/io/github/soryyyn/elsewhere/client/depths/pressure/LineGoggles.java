package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Goggles on a vacuum line: how hard what its run joins pulls, in atm. In the void also how far down it goes, which tells where a piece is
 * gone, and where it is about to cave in for want of a crystal rope. Nothing while there is nothing to tell.
 */
public class LineGoggles extends TooltipBehaviour<VacuumLineBlockEntity> implements IHaveGoggleInformation {
    private static final int WALKS = 10;
    private LineRun run = LineRun.NONE;
    private long walked = -WALKS;

    public LineGoggles(VacuumLineBlockEntity pipe) {
        super(pipe);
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
        if (run.holders().isEmpty() && weak.isEmpty())
            return false;
        lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        if (!run.holders().isEmpty())
            lang().translate("goggles.pressure", PressureHolder.shown(run.atm(level))).forGoggles(tooltip, 1);
        if (Pressure.inVoid(level, run.lowest()))
            lang().translate("goggles.vacuum_line.depth", run.lowest()).forGoggles(tooltip, 1);
        weak.ifPresent(pos -> lang().translate("goggles.vacuum_line.weak", pos.getY()).style(ChatFormatting.RED).forGoggles(tooltip, 1));
        return true;
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }
}
