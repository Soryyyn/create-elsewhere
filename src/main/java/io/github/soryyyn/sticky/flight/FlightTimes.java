package io.github.soryyyn.sticky.flight;

import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.bee.BeeVariant;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** How long a bee flies from one place to another, what that costs in honey, and which bees can do it. */
public final class FlightTimes {
    private FlightTimes() {
    }

    /**
     * @param ticks   from leaving to arriving
     * @param honeyMb honey the hive pays when the bee leaves
     * @param bees    the bees that can fly it, the one to send first first
     */
    public record Trip(int ticks, int honeyMb, List<BeeVariant> bees) {
        public int seconds() {
            return (ticks + 19) / 20;
        }
    }

    public static Trip plan(ResourceKey<Level> from, Vec3 start, ResourceKey<Level> to, Vec3 end) {
        if (from == Level.END || to == Level.END)
            return new Trip(StickyConfig.END_TICKS, StickyConfig.END_HONEY_MB, List.of(BeeVariant.END));
        if (from == Level.NETHER || to == Level.NETHER)
            return new Trip(StickyConfig.NETHER_TICKS, StickyConfig.NETHER_HONEY_MB, List.of(BeeVariant.NETHER));
        int ticks = StickyConfig.OVERWORLD_MAX_TICKS;
        if (from.equals(to))
            ticks = (int) Math.min(ticks,
                StickyConfig.OVERWORLD_BASE_TICKS + start.distanceTo(end) * 20 / StickyConfig.OVERWORLD_BLOCKS_PER_SECOND);
        return new Trip(ticks, StickyConfig.OVERWORLD_HONEY_MB,
            List.of(BeeVariant.COMMON, BeeVariant.NETHER, BeeVariant.END));
    }
}
