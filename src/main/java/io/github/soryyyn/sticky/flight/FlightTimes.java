package io.github.soryyyn.sticky.flight;

import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How long a bee flies from one place to another, what that costs in honey, and which upgrades the hive needs for it. */
public final class FlightTimes {
    private FlightTimes() {
    }

    /**
     * @param ticks   from leaving to arriving
     * @param honeyMb honey the hive pays when the bee leaves, for the trip itself (see {@link #honeyMb(int)})
     * @param needs   the upgrades the sending hive needs for it, as a mask of {@link HiveUpgrade#bit()}
     */
    public record Trip(int ticks, int honeyMb, int needs) {
        public int seconds() {
            return (ticks + 19) / 20;
        }

        /** The honey for the trip with {@code stacks} item stacks on board. */
        public int honeyMb(int stacks) {
            return honeyMb + Math.max(0, stacks) * StickyConfig.HONEY_PER_STACK_MB;
        }

        /** The same trip, ending at a player: the hive needs Compass Frame too. */
        public Trip toPlayer() {
            return new Trip(ticks, honeyMb, needs | HiveUpgrade.COMPASS_FRAME.bit());
        }

        /** The first upgrade a hive with {@code upgrades} lacks for this trip, or null if it can fly it. */
        public @Nullable HiveUpgrade missing(int upgrades) {
            return HiveUpgrade.missing(needs, upgrades);
        }

        public boolean flyableWith(int upgrades) {
            return missing(upgrades) == null;
        }
    }

    public static Trip plan(ResourceKey<Level> from, Vec3 start, ResourceKey<Level> to, Vec3 end) {
        int needs = 0;
        if (from == Level.NETHER || to == Level.NETHER)
            needs |= HiveUpgrade.BLAZE_FRAME.bit();
        if (from == Level.END || to == Level.END)
            needs |= HiveUpgrade.CHORUS_FRAME.bit();
        if (HiveUpgrade.CHORUS_FRAME.in(needs))
            return new Trip(StickyConfig.END_TICKS, StickyConfig.END_HONEY_MB, needs);
        if (HiveUpgrade.BLAZE_FRAME.in(needs))
            return new Trip(StickyConfig.NETHER_TICKS, StickyConfig.NETHER_HONEY_MB, needs);
        if (!from.equals(to))
            return new Trip(StickyConfig.OTHER_DIMENSION_TICKS, StickyConfig.OTHER_DIMENSION_HONEY_MB, 0);
        double distance = start.distanceTo(end);
        // never shorter than the bee takes to be seen flying off and landing at its own speed
        int ticks = (int) Math.min(Integer.MAX_VALUE / 2, Math.max(FlightPlanner.seenTicks(start, end),
            StickyConfig.OVERWORLD_BASE_TICKS + distance * 20 / StickyConfig.OVERWORLD_BLOCKS_PER_SECOND));
        int legs = Math.max(1, (int) Math.ceil(distance / StickyConfig.OVERWORLD_HONEY_BLOCKS));
        return new Trip(ticks, (int) Math.min(Integer.MAX_VALUE / 2, (long) legs * StickyConfig.OVERWORLD_HONEY_MB), 0);
    }

    /** A flight time for people: "45s", "2m 05s". */
    public static String format(int seconds) {
        return seconds < 60 ? seconds + "s" : seconds / 60 + "m " + String.format("%02d", seconds % 60) + "s";
    }
}
