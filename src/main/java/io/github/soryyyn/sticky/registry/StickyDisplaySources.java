package io.github.soryyyn.sticky.registry;

import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.api.registry.CreateRegistries;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryFlightsDisplaySource;
import net.minecraft.core.Registry;

/** What Display Links can read from this mod's blocks. Names come from "create_sticky.display_source.&lt;id&gt;". */
public final class StickyDisplaySources {
    public static final ApiaryFlightsDisplaySource APIARY_FLIGHTS = Registry.register(CreateRegistries.DISPLAY_SOURCE,
        CreateSticky.asResource("apiary_flights"), new ApiaryFlightsDisplaySource());

    private StickyDisplaySources() {
    }

    public static void register() {
        DisplaySource.BY_BLOCK.add(StickyBlocks.APIARY, APIARY_FLIGHTS);
    }
}
