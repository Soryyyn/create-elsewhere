package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkContext;
import com.zurrtum.create.content.redstone.displayLink.source.NumericSingleLineDisplaySource;
import com.zurrtum.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A Display Link's reading of how deep something goes, as a y level: a vacuum line down to its Foot Valve, a Rope Pulley to what hangs on it. */
public class DepthDisplaySource extends NumericSingleLineDisplaySource {
    @Override
    protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        return switch (context.getSourceBlockEntity()) {
            case VacuumLineBlockEntity line -> y(LineRun.of(context.level(), line.getBlockPos()).deepest(context.level()));
            case PulleyBlockEntity pulley -> y(pulley.getBlockPos().getY() - 1 - Math.round(pulley.offset));
            case null, default -> EMPTY_LINE;
        };
    }

    private static MutableComponent y(int level) {
        return Component.literal(Integer.toString(level));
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
