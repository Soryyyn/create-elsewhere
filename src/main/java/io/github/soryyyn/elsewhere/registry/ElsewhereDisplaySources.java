package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.api.registry.CreateRegistries;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneFlightsDisplaySource;
import net.minecraft.core.Registry;

/** What Display Links can read from this mod's blocks. Names come from "create_elsewhere.display_source.&lt;id&gt;". */
public final class ElsewhereDisplaySources {
    public static final DroneFlightsDisplaySource DRONE_FLIGHTS = Registry.register(CreateRegistries.DISPLAY_SOURCE,
        CreateElsewhere.asResource("drone_flights"), new DroneFlightsDisplaySource());

    private ElsewhereDisplaySources() {
    }

    public static void register() {
        DisplaySource.BY_BLOCK.add(ElsewhereBlocks.DRONEPORT, DRONE_FLIGHTS);
    }
}
