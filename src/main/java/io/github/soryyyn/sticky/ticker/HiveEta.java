package io.github.soryyyn.sticky.ticker;

import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.flight.BeeFlight;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.FlightTimes;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * How long a bee takes to bring an order from a stock ticker's network to the player: from the hives next to the
 * network's packagers, the quickest one that can make the trip.
 */
public final class HiveEta {
    private HiveEta() {
    }

    /** What stops the quickest hive, in order from worst to best. */
    public enum Problem {
        NO_HIVE, NO_BEE, NO_HONEY, NONE,
        /** Picked up with Carry On (only on the Hive Link screen). */
        CARRIED
    }

    /** @param needed the bee the trip needs (for NO_BEE) */
    public record Estimate(int seconds, Problem problem, BeeVariant needed) {
        static final Estimate NO_HIVE = new Estimate(0, Problem.NO_HIVE, BeeVariant.COMMON);
    }

    public static Estimate forTicker(ServerPlayer player, BlockPos tickerPos) {
        Level level = player.level();
        if (!(level.getBlockEntity(tickerPos) instanceof StockTickerBlockEntity ticker))
            return Estimate.NO_HIVE;
        LogisticallyLinkedBehaviour network = ticker.getBehaviour(LogisticallyLinkedBehaviour.TYPE);
        if (network == null || network.freqId == null)
            return Estimate.NO_HIVE;
        Estimate best = Estimate.NO_HIVE;
        for (MechanicalHiveBlockEntity hive : hives(network)) {
            Estimate estimate = estimate(hive, player);
            if (estimate.problem().ordinal() > best.problem().ordinal()
                || estimate.problem() == best.problem() && estimate.seconds() < best.seconds())
                best = estimate;
        }
        return best;
    }

    /** The hives next to the packagers of the network {@code network} belongs to. */
    private static List<MechanicalHiveBlockEntity> hives(LogisticallyLinkedBehaviour network) {
        List<MechanicalHiveBlockEntity> hives = new ArrayList<>();
        for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network.freqId, false)) {
            if (!(link.blockEntity instanceof PackagerLinkBlockEntity packagerLink))
                continue;
            PackagerBlockEntity packager = packagerLink.getPackager();
            if (packager == null || packager.getLevel() == null)
                continue;
            for (Direction side : Direction.values()) {
                if (packager.getLevel().getBlockEntity(packager.getBlockPos().relative(side))
                    instanceof MechanicalHiveBlockEntity part) {
                    MechanicalHiveBlockEntity hive = part.getControllerBE();
                    if (hive != null && !hives.contains(hive))
                        hives.add(hive);
                }
            }
        }
        return hives;
    }

    public static Estimate estimate(MechanicalHiveBlockEntity hive, ServerPlayer player) {
        hive.updateDirectory();
        return HiveDirectory.get(player.level().getServer()).get(hive.globalPos())
            .map(entry -> estimate(entry, player)).orElse(Estimate.NO_HIVE);
    }

    /** From what is known of the hive, also while it is unloaded. */
    public static Estimate estimate(HiveDirectory.Entry hive, ServerPlayer player) {
        FlightTimes.Trip trip = FlightTimes.plan(hive.pos().dimension(), hive.launchPoint(),
            player.level().dimension(), player.position());
        if (hive.royal())
            trip = trip.royal();
        BeeVariant needed = trip.bees().getFirst();
        List<BeeFlight> out = BeeFlights.get(player.level().getServer()).from(hive.pos());
        boolean bee = trip.bees().stream().anyMatch(variant -> hive.bees(variant) > 0
            || out.stream().anyMatch(flight -> flight.variant() == variant));
        if (!bee)
            return new Estimate(trip.seconds(), Problem.NO_BEE, needed);
        if (hive.honeyMb() < trip.honeyMb(1))
            return new Estimate(trip.seconds(), Problem.NO_HONEY, needed);
        return new Estimate(trip.seconds(), Problem.NONE, needed);
    }
}
