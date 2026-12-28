package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.redstone.displayLink.DisplayLinkContext;
import com.zurrtum.create.content.redstone.displayLink.source.NumericSingleLineDisplaySource;
import com.zurrtum.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;

/**
 * A Display Link's reading of a holder's vacuum, as goggles show it: how strong it is, or how full the holder is of it. A line shows what
 * it joins, a pump what it pumps from. Where there is more than one strength, the strongest.
 */
public abstract class VacuumDisplaySource extends NumericSingleLineDisplaySource {
    public static class Strength extends VacuumDisplaySource {
        @Override
        String shows(Level level, LineRun run) {
            return String.valueOf(run.strengths(level).stream().max(Integer::compare).orElse(0));
        }

        @Override
        String shows(PressureHolder holder) {
            return String.valueOf(holder.strength());
        }
    }

    public static class Left extends VacuumDisplaySource {
        @Override
        String shows(Level level, LineRun run) {
            return PressureHolder.percent(run.full(level)) + "%";
        }

        @Override
        String shows(PressureHolder holder) {
            return PressureHolder.percent(holder.full()) + "%";
        }
    }

    abstract String shows(Level level, LineRun run);

    abstract String shows(PressureHolder holder);

    @Override
    protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        Level level = context.level();
        return switch (level.getBlockEntity(context.getSourcePos())) {
            case VacuumLineBlockEntity line -> Component.literal(shows(level, LineRun.of(level, line.getBlockPos())));
            case VacuumGaugeBlockEntity gauge -> Component.literal(shows(level, LineRun.of(level, gauge.getBlockPos())));
            case VacuumPumpBlockEntity pump -> Component.literal(shows(level, pump.back()));
            case PressureHolder holder -> Component.literal(shows(holder));
            case null, default -> ZERO.copy();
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
