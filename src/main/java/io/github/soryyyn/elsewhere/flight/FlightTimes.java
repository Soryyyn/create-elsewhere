package io.github.soryyyn.elsewhere.flight;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** How long a drone flies from one place to another and what that costs in Gloam. Every port flies every trip. */
public final class FlightTimes {
    private FlightTimes() {
    }

    /**
     * @param ticks   from leaving to arriving
     * @param gloamMb Gloam the port pays when the drone leaves, for the trip itself (see {@link #gloamMb(int)})
     */
    public record Trip(int ticks, int gloamMb) {
        public int seconds() {
            return (ticks + 19) / 20;
        }

        /** The Gloam for the trip with {@code stacks} item stacks on board. */
        public int gloamMb(int stacks) {
            return gloamMb + Math.max(0, stacks) * ElsewhereConfig.GLOAM_PER_STACK_MB;
        }
    }

    public static Trip plan(ResourceKey<Level> from, Vec3 start, ResourceKey<Level> to, Vec3 end) {
        if (from == Level.END || to == Level.END)
            return new Trip(ElsewhereConfig.END_TICKS, ElsewhereConfig.END_GLOAM_MB);
        if (from == Level.NETHER || to == Level.NETHER)
            return new Trip(ElsewhereConfig.NETHER_TICKS, ElsewhereConfig.NETHER_GLOAM_MB);
        if (!from.equals(to))
            return new Trip(ElsewhereConfig.OTHER_DIMENSION_TICKS, ElsewhereConfig.OTHER_DIMENSION_GLOAM_MB);
        double distance = start.distanceTo(end);
        // never shorter than the drone takes to be seen flying off and landing at its own speed
        int ticks = (int) Math.min(Integer.MAX_VALUE / 2, Math.max(FlightPlanner.seenTicks(start, end),
            ElsewhereConfig.OVERWORLD_BASE_TICKS + distance * 20 / ElsewhereConfig.OVERWORLD_BLOCKS_PER_SECOND));
        int legs = Math.max(1, (int) Math.ceil(distance / ElsewhereConfig.OVERWORLD_GLOAM_BLOCKS));
        return new Trip(ticks, (int) Math.min(Integer.MAX_VALUE / 2, (long) legs * ElsewhereConfig.OVERWORLD_GLOAM_MB));
    }

    /** A flight time for people: "45s", "2m 05s". */
    public static String format(int seconds) {
        return seconds < 60 ? seconds + "s" : seconds / 60 + "m " + String.format("%02d", seconds % 60) + "s";
    }
}
