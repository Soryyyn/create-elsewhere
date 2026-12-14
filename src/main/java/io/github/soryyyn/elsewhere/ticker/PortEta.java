package io.github.soryyyn.elsewhere.ticker;

import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import io.github.soryyyn.elsewhere.flight.DroneFlight;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.flight.FlightTimes;
import io.github.soryyyn.elsewhere.droneport.PortDirectory;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * How long a drone takes to bring an order from a stock ticker's network to the player: from the ports next to the
 * network's packagers, the quickest one that can make the trip (it needs a Compass Module, and a Blaze or Chorus Module to cross into the
 * Nether or the End).
 */
public final class PortEta {
    private PortEta() {
    }

    /** What stops the quickest port, in order from worst to best. */
    public enum Problem {
        NO_PORT, NO_DRONE, HATCH_BLOCKED, NO_MODULE, NO_WAX, NONE
    }

    /** @param needed the module the port lacks for the trip (for NO_MODULE) */
    public record Estimate(int seconds, Problem problem, PortModule needed) {
        static final Estimate NO_PORT = new Estimate(0, Problem.NO_PORT, PortModule.COMPASS_MODULE);
    }

    public static Estimate forTicker(ServerPlayer player, BlockPos tickerPos) {
        Level level = player.level();
        if (!(level.getBlockEntity(tickerPos) instanceof StockTickerBlockEntity ticker))
            return Estimate.NO_PORT;
        LogisticallyLinkedBehaviour network = ticker.getBehaviour(LogisticallyLinkedBehaviour.TYPE);
        if (network == null || network.freqId == null)
            return Estimate.NO_PORT;
        Estimate best = Estimate.NO_PORT;
        for (DroneportBlockEntity port : ports(network)) {
            Estimate estimate = estimate(port, player);
            if (estimate.problem().ordinal() > best.problem().ordinal()
                || estimate.problem() == best.problem() && estimate.seconds() < best.seconds())
                best = estimate;
        }
        return best;
    }

    /** The ports next to the packagers of the network {@code network} belongs to. */
    private static List<DroneportBlockEntity> ports(LogisticallyLinkedBehaviour network) {
        List<DroneportBlockEntity> ports = new ArrayList<>();
        for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network.freqId, false)) {
            if (!(link.blockEntity instanceof PackagerLinkBlockEntity packagerLink))
                continue;
            PackagerBlockEntity packager = packagerLink.getPackager();
            if (packager == null || packager.getLevel() == null)
                continue;
            for (Direction side : Direction.values()) {
                if (packager.getLevel().getBlockEntity(packager.getBlockPos().relative(side))
                    instanceof DroneportBlockEntity port && !ports.contains(port))
                    ports.add(port);
            }
        }
        return ports;
    }

    public static Estimate estimate(DroneportBlockEntity port, ServerPlayer player) {
        port.updateDirectory();
        return PortDirectory.get(player.level().getServer()).get(port.globalPos())
            .map(entry -> estimate(entry, player)).orElse(Estimate.NO_PORT);
    }

    /** From what is known of the port, also while it is unloaded. */
    public static Estimate estimate(PortDirectory.Entry port, ServerPlayer player) {
        FlightTimes.Trip trip = FlightTimes.plan(port.pos().dimension(), port.launchPoint(),
            player.level().dimension(), player.position()).toPlayer();
        List<DroneFlight> out = DroneFlights.get(player.level().getServer()).from(port.pos());
        if (port.drones() == 0 && out.isEmpty())
            return new Estimate(trip.seconds(), Problem.NO_DRONE, PortModule.COMPASS_MODULE);
        if (port.hatchBlocked())
            return new Estimate(trip.seconds(), Problem.HATCH_BLOCKED, PortModule.COMPASS_MODULE);
        PortModule missing = trip.missing(port.modules());
        if (missing != null)
            return new Estimate(trip.seconds(), Problem.NO_MODULE, missing);
        if (port.waxMb() < trip.waxMb(1))
            return new Estimate(trip.seconds(), Problem.NO_WAX, PortModule.COMPASS_MODULE);
        return new Estimate(trip.seconds(), Problem.NONE, PortModule.COMPASS_MODULE);
    }
}
