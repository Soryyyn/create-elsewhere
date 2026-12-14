package io.github.soryyyn.elsewhere.flight;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How long a drone flies from one place to another, what that costs in wax, and which modules the port needs for it. */
public final class FlightTimes {
    private FlightTimes() {
    }

    /**
     * @param ticks   from leaving to arriving
     * @param waxMb wax the port pays when the drone leaves, for the trip itself (see {@link #waxMb(int)})
     * @param needs   the modules the sending port needs for it, as a mask of {@link PortModule#bit()}
     */
    public record Trip(int ticks, int waxMb, int needs) {
        public int seconds() {
            return (ticks + 19) / 20;
        }

        /** The wax for the trip with {@code stacks} item stacks on board. */
        public int waxMb(int stacks) {
            return waxMb + Math.max(0, stacks) * ElsewhereConfig.WAX_PER_STACK_MB;
        }

        /** The same trip, ending at a player: the port needs Compass Module too. */
        public Trip toPlayer() {
            return new Trip(ticks, waxMb, needs | PortModule.COMPASS_MODULE.bit());
        }

        /** The first module a port with {@code modules} lacks for this trip, or null if it can fly it. */
        public @Nullable PortModule missing(int modules) {
            return PortModule.missing(needs, modules);
        }

        public boolean flyableWith(int modules) {
            return missing(modules) == null;
        }
    }

    public static Trip plan(ResourceKey<Level> from, Vec3 start, ResourceKey<Level> to, Vec3 end) {
        int needs = 0;
        if (from == Level.NETHER || to == Level.NETHER)
            needs |= PortModule.BLAZE_MODULE.bit();
        if (from == Level.END || to == Level.END)
            needs |= PortModule.CHORUS_MODULE.bit();
        if (PortModule.CHORUS_MODULE.in(needs))
            return new Trip(ElsewhereConfig.END_TICKS, ElsewhereConfig.END_WAX_MB, needs);
        if (PortModule.BLAZE_MODULE.in(needs))
            return new Trip(ElsewhereConfig.NETHER_TICKS, ElsewhereConfig.NETHER_WAX_MB, needs);
        if (!from.equals(to))
            return new Trip(ElsewhereConfig.OTHER_DIMENSION_TICKS, ElsewhereConfig.OTHER_DIMENSION_WAX_MB, 0);
        double distance = start.distanceTo(end);
        // never shorter than the drone takes to be seen flying off and landing at its own speed
        int ticks = (int) Math.min(Integer.MAX_VALUE / 2, Math.max(FlightPlanner.seenTicks(start, end),
            ElsewhereConfig.OVERWORLD_BASE_TICKS + distance * 20 / ElsewhereConfig.OVERWORLD_BLOCKS_PER_SECOND));
        int legs = Math.max(1, (int) Math.ceil(distance / ElsewhereConfig.OVERWORLD_WAX_BLOCKS));
        return new Trip(ticks, (int) Math.min(Integer.MAX_VALUE / 2, (long) legs * ElsewhereConfig.OVERWORLD_WAX_MB), 0);
    }

    /** A flight time for people: "45s", "2m 05s". */
    public static String format(int seconds) {
        return seconds < 60 ? seconds + "s" : seconds / 60 + "m " + String.format("%02d", seconds % 60) + "s";
    }
}
