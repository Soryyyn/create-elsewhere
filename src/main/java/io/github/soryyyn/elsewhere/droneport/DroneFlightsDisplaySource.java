package io.github.soryyyn.elsewhere.droneport;

import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkContext;
import com.zurrtum.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.zurrtum.create.content.trains.display.FlapDisplayBlockEntity;
import com.zurrtum.create.content.trains.display.FlapDisplayLayout;
import com.zurrtum.create.content.trains.display.FlapDisplaySection;
import io.github.soryyyn.elsewhere.flight.DroneFlight;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The Droneport's flight board, for a Display Link: its drones out, soonest landing first, like Create's train departure
 * boards. On a Display Board each drone is a row of when it lands, where it flies (a port's address, a player, or home)
 * and what it carries; other displays get the same as one line per drone.
 */
public class DroneFlightsDisplaySource extends DisplaySource {
    private static final String KEY = "create_elsewhere.display_source.drone_flights.";
    private static final float GAP = 8;
    private static final float TIME_WIDTH = 20;
    private static final List<MutableComponent> EMPTY_ROW = List.of(WHITESPACE, WHITESPACE, WHITESPACE);

    @Override
    public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        List<MutableComponent> lines = new ArrayList<>();
        for (List<MutableComponent> row : rows(context, stats.maxRows()))
            lines.add(Component.empty().append(row.get(0)).append(" ").append(row.get(1)).append(" ")
                .append(row.get(2)));
        return lines;
    }

    @Override
    public List<List<MutableComponent>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
        List<List<MutableComponent>> rows = new ArrayList<>(rows(context, stats.maxRows()));
        while (rows.size() < stats.maxRows())
            rows.add(EMPTY_ROW);
        return rows;
    }

    /** One row per drone out: when it lands, where it flies, what it carries. */
    private static List<List<MutableComponent>> rows(DisplayLinkContext context, int max) {
        if (!(context.level() instanceof ServerLevel level)
            || !(context.getSourceBlockEntity() instanceof DroneportBlockEntity port))
            return List.of();
        MinecraftServer server = level.getServer();
        long now = DroneFlights.now(server);
        List<DroneFlight> flights = new ArrayList<>(DroneFlights.get(server).from(port.globalPos()));
        flights.sort(Comparator.comparingLong(DroneFlight::end));
        List<List<MutableComponent>> rows = new ArrayList<>();
        for (DroneFlight flight : flights) {
            if (rows.size() >= max)
                break;
            rows.add(List.of(time(flight.end() - now), where(flight), cargo(flight.cargo())));
        }
        return rows;
    }

    /** When the drone lands: "now", in 5 second steps, then minutes. */
    private static MutableComponent time(long ticks) {
        if (ticks < 40)
            return Component.translatable(KEY + "now");
        int seconds = Mth.ceil(ticks / 20f / 5) * 5;
        if (seconds < 60)
            return Component.translatable(KEY + "seconds", seconds);
        return Component.translatable(KEY + "minutes", Mth.ceil(seconds / 60f));
    }

    private static MutableComponent where(DroneFlight flight) {
        if (flight.returning())
            return Component.translatable(KEY + "home");
        if (flight.pickup() != null)
            return Component.translatable(KEY + "pickup");
        return flight.address().isEmpty() ? Component.literal("?") : Component.literal(flight.address());
    }

    private static MutableComponent cargo(ItemStack cargo) {
        if (cargo.isEmpty())
            return Component.literal("-");
        return Component.literal(cargo.getCount() + " ").append(cargo.getHoverName());
    }

    @Override
    public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity flapDisplay,
        FlapDisplayLayout layout) {
        String name = "DroneportFlights" + flapDisplay.xSize;
        if (layout.isLayout(name))
            return;
        float total = flapDisplay.xSize * 32f - 4 - GAP * 2 - TIME_WIDTH;
        int whereChars = Math.round(total * 0.42f / FlapDisplaySection.MONOSPACE);
        int cargoChars = (int) ((total - whereChars * FlapDisplaySection.MONOSPACE) / FlapDisplaySection.MONOSPACE);
        layout.configure(name, List.of(
            new FlapDisplaySection(TIME_WIDTH, "arrival_time", true, true),
            new FlapDisplaySection(whereChars * FlapDisplaySection.MONOSPACE, "alphabet", false, true),
            new FlapDisplaySection(cargoChars * FlapDisplaySection.MONOSPACE, "alphabet", false, false)));
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 20;
    }
}
