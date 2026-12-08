package io.github.soryyyn.sticky.flight;

import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.bee.BeeVariant;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * How long a bee flies from one place to another, what that costs in honey, and which bees can do it: Nether bees to
 * and from the Nether, End bees the End, Sculk bees caves ({@link Caves}), any bee the rest.
 */
public final class FlightTimes {
    private FlightTimes() {
    }

    /**
     * @param ticks   from leaving to arriving
     * @param honeyMb honey the hive pays when the bee leaves, for the trip itself (see {@link #honeyMb(int)})
     * @param bees    the bees that can fly it, the one to send first first
     */
    public record Trip(int ticks, int honeyMb, List<BeeVariant> bees) {
        public int seconds() {
            return (ticks + 19) / 20;
        }

        /** The same trip flown on Royal Jelly: 1.5 times as fast. */
        public Trip royal() {
            return new Trip(royalTicks(ticks), honeyMb, bees);
        }

        /** The honey for the trip with {@code stacks} item stacks on board. */
        public int honeyMb(int stacks) {
            return honeyMb + Math.max(0, stacks) * StickyConfig.HONEY_PER_STACK_MB;
        }
    }

    public static Trip plan(MinecraftServer server, ResourceKey<Level> from, Vec3 start, ResourceKey<Level> to,
        Vec3 end) {
        if (from == Level.END || to == Level.END)
            return new Trip(StickyConfig.END_TICKS, StickyConfig.END_HONEY_MB, BeeVariant.Kind.END.variants());
        if (from == Level.NETHER || to == Level.NETHER)
            return new Trip(StickyConfig.NETHER_TICKS, StickyConfig.NETHER_HONEY_MB, BeeVariant.Kind.NETHER.variants());
        List<BeeVariant> any = new ArrayList<>();
        if (Caves.isCave(server, from, start) || Caves.isCave(server, to, end))
            any.addAll(BeeVariant.Kind.SCULK.variants());
        else
            for (BeeVariant.Kind kind : BeeVariant.Kind.values())
                any.addAll(kind.variants());
        if (!from.equals(to))
            return new Trip(StickyConfig.OTHER_DIMENSION_TICKS, StickyConfig.OTHER_DIMENSION_HONEY_MB, any);
        double distance = start.distanceTo(end);
        int ticks = (int) Math.min(Integer.MAX_VALUE / 2,
            StickyConfig.OVERWORLD_BASE_TICKS + distance * 20 / StickyConfig.OVERWORLD_BLOCKS_PER_SECOND);
        int legs = Math.max(1, (int) Math.ceil(distance / StickyConfig.OVERWORLD_HONEY_BLOCKS));
        return new Trip(ticks, (int) Math.min(Integer.MAX_VALUE / 2, (long) legs * StickyConfig.OVERWORLD_HONEY_MB), any);
    }

    /** A flight time for people: "45s", "2m 05s". */
    /** How long a leg of {@code ticks} takes on Royal Jelly: bees fly 1.5 times as fast. */
    public static int royalTicks(int ticks) {
        return Math.max(1, Math.round(ticks / 1.5f));
    }

    public static String format(int seconds) {
        return seconds < 60 ? seconds + "s" : seconds / 60 + "m " + String.format("%02d", seconds % 60) + "s";
    }
}
