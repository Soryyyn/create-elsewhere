package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.redstone.displayLink.DisplayLinkContext;
import com.zurrtum.create.content.redstone.displayLink.source.NumericSingleLineDisplaySource;
import com.zurrtum.create.content.redstone.displayLink.target.DisplayTargetStats;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;

/** A Display Link's reading of how hard a block pulls, in VU, as goggles show it. A line shows what it joins, a pump what it pumps from. */
public class VacuumDisplaySource extends NumericSingleLineDisplaySource {
    @Override
    protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        return Component.translatable(CreateElsewhere.ID + ".display_source.vacuum.vu", PressureHolder.shown(vu(context.level(), context.getSourcePos())));
    }

    private static float vu(Level level, BlockPos pos) {
        return switch (level.getBlockEntity(pos)) {
            case VacuumLineBlockEntity line -> LineRun.of(level, line.getBlockPos()).vu(level);
            case VacuumPumpBlockEntity pump -> pump.back().vu(level);
            case VacuumRegulatorBlockEntity regulator -> regulator.goesOut();
            case PressureHolder holder -> holder.vu();
            case null, default -> 0;
        };
    }

    @Override
    public boolean allowsLabeling(DisplayLinkContext context) {
        return true;
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 20;
    }
}
