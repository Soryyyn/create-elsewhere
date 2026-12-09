package io.github.soryyyn.sticky.ticker;

import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.github.soryyyn.sticky.flight.BeeFlight;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.FlightTimes;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * How long a bee takes to bring an order from a stock ticker's network to the player: from the hives next to the
 * network's packagers, the quickest one that can make the trip (it needs a Compass Frame, and a Blaze or Chorus Frame to cross into the
 * Nether or the End).
 */
public final class HiveEta {
    private HiveEta() {
    }

    /** What stops the quickest hive, in order from worst to best. */
    public enum Problem {
        NO_HIVE, NO_BEE, NO_UPGRADE, NO_HONEY, NONE
    }

    /** @param needed the upgrade the hive lacks for the trip (for NO_UPGRADE) */
    public record Estimate(int seconds, Problem problem, HiveUpgrade needed) {
        static final Estimate NO_HIVE = new Estimate(0, Problem.NO_HIVE, HiveUpgrade.COMPASS_FRAME);
    }

    public static Estimate forTicker(ServerPlayer player, BlockPos tickerPos) {
        Level level = player.level();
        if (!(level.getBlockEntity(tickerPos) instanceof StockTickerBlockEntity ticker))
            return Estimate.NO_HIVE;
        LogisticallyLinkedBehaviour network = ticker.getBehaviour(LogisticallyLinkedBehaviour.TYPE);
        if (network == null || network.freqId == null)
            return Estimate.NO_HIVE;
        Estimate best = Estimate.NO_HIVE;
        for (ApiaryBlockEntity hive : hives(network)) {
            Estimate estimate = estimate(hive, player);
            if (estimate.problem().ordinal() > best.problem().ordinal()
                || estimate.problem() == best.problem() && estimate.seconds() < best.seconds())
                best = estimate;
        }
        return best;
    }

    /** The hives next to the packagers of the network {@code network} belongs to. */
    private static List<ApiaryBlockEntity> hives(LogisticallyLinkedBehaviour network) {
        List<ApiaryBlockEntity> hives = new ArrayList<>();
        for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network.freqId, false)) {
            if (!(link.blockEntity instanceof PackagerLinkBlockEntity packagerLink))
                continue;
            PackagerBlockEntity packager = packagerLink.getPackager();
            if (packager == null || packager.getLevel() == null)
                continue;
            for (Direction side : Direction.values()) {
                if (packager.getLevel().getBlockEntity(packager.getBlockPos().relative(side))
                    instanceof ApiaryBlockEntity hive && !hives.contains(hive))
                    hives.add(hive);
            }
        }
        return hives;
    }

    public static Estimate estimate(ApiaryBlockEntity hive, ServerPlayer player) {
        hive.updateDirectory();
        return HiveDirectory.get(player.level().getServer()).get(hive.globalPos())
            .map(entry -> estimate(entry, player)).orElse(Estimate.NO_HIVE);
    }

    /** From what is known of the hive, also while it is unloaded. */
    public static Estimate estimate(HiveDirectory.Entry hive, ServerPlayer player) {
        FlightTimes.Trip trip = FlightTimes.plan(hive.pos().dimension(), hive.launchPoint(),
            player.level().dimension(), player.position()).toPlayer();
        List<BeeFlight> out = BeeFlights.get(player.level().getServer()).from(hive.pos());
        if (hive.bees() == 0 && out.isEmpty())
            return new Estimate(trip.seconds(), Problem.NO_BEE, HiveUpgrade.COMPASS_FRAME);
        HiveUpgrade missing = trip.missing(hive.upgrades());
        if (missing != null)
            return new Estimate(trip.seconds(), Problem.NO_UPGRADE, missing);
        if (hive.honeyMb() < trip.honeyMb(1))
            return new Estimate(trip.seconds(), Problem.NO_HONEY, HiveUpgrade.COMPASS_FRAME);
        return new Estimate(trip.seconds(), Problem.NONE, HiveUpgrade.COMPASS_FRAME);
    }
}
