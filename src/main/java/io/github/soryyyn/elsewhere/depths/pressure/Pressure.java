package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.depths.Depth;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * How hard the void pulls, in atm counted up from 0: 1 just under the islands, then evenly more down to 10 at the bottom.
 * A Void Lung hanging there is emptied until it pulls as hard. Outside the End there is none.
 */
public final class Pressure {
    public static final float DEEPEST = 10;

    private Pressure() {
    }

    public static float at(Level level, double y) {
        if (level.dimension() != Level.END)
            return 0;
        return 1 + (DEEPEST - 1) * Mth.clamp((float) (y / Depth.BOTTOM), 0, 1);
    }

    /** Below the islands. */
    public static boolean inVoid(Level level, double y) {
        return level.dimension() == Level.END && y < 0;
    }
}
