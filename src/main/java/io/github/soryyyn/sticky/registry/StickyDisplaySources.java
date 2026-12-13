package io.github.soryyyn.sticky.registry;

import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.api.registry.CreateRegistries;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.droneport.DroneFlightsDisplaySource;
import net.minecraft.core.Registry;

/** What Display Links can read from this mod's blocks. Names come from "create_sticky.display_source.&lt;id&gt;". */
public final class StickyDisplaySources {
    public static final DroneFlightsDisplaySource DRONE_FLIGHTS = Registry.register(CreateRegistries.DISPLAY_SOURCE,
        CreateSticky.asResource("drone_flights"), new DroneFlightsDisplaySource());

    private StickyDisplaySources() {
    }

    public static void register() {
        DisplaySource.BY_BLOCK.add(StickyBlocks.DRONEPORT, DRONE_FLIGHTS);
    }
}
