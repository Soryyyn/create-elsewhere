package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.zurrtum.create.AllSchedules;
import com.zurrtum.create.catnip.data.Glob;
import com.zurrtum.create.catnip.data.Pair;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.graph.DiscoveredPath;
import com.zurrtum.create.content.trains.schedule.ScheduleRuntime;
import com.zurrtum.create.content.trains.schedule.destination.TextScheduleInstruction;
import com.zurrtum.create.content.trains.station.GlobalStation;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The entry "Teleport to Unstable Station" of a schedule: the train drives to the nearest Unstable Station on its tracks, and from there
 * it is sent to the one with that name ({@link Passages}). The entry after it starts once it stands there.
 */
public class TeleportInstruction extends TextScheduleInstruction {
    public static final Identifier ID = CreateElsewhere.asResource("teleport");

    public TeleportInstruction(Identifier id) {
        super(id);
    }

    static void register() {
        AllSchedules.INSTRUCTION_TYPES.add(Pair.of(ID, TeleportInstruction::new));
    }

    @Override
    public boolean supportsConditions() {
        return false;
    }

    /** Whether that is a station it goes to. A * in it stands for any letters, as in Create's own entries. */
    public boolean goesTo(GlobalStation station) {
        return station.name.matches(Glob.toRegexPattern(getLabelText(), ""));
    }

    @Override
    public @Nullable DiscoveredPath start(ScheduleRuntime runtime, Level level) {
        Train train = runtime.train;
        if (!train.hasForwardConductor() && !train.hasBackwardConductor()) {
            train.status.missingConductor();
            runtime.startCooldown();
            return null;
        }
        UnstableStations unstable = UnstableStations.of(level.getServer());
        GlobalStation here = train.getCurrentStation();
        if (here != null && unstable.has(here))
            return new DiscoveredPath(0, 0, List.of(), here);
        List<GlobalStation> from = new ArrayList<>(unstable.on(train.graph));
        from.removeIf(this::goesTo);
        DiscoveredPath path = from.isEmpty() ? null : train.navigation.findPathTo(new ArrayList<>(from), Double.MAX_VALUE);
        if (path == null) {
            train.status.failedNavigation();
            runtime.startCooldown();
        }
        return path;
    }
}
