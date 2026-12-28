package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.depths.Depth;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * How hard the void pulls: 1 just under the islands, then evenly more down to 10 at the bottom. What hangs there gets vacuum of that
 * strength, in whole numbers. Outside the End there is none.
 */
public final class Pressure {
    public static final float DEEPEST = 10;

    /** From here on it is as strong as at the bottom: only the last block of the void pulls exactly that hard. */
    private static final float BOTTOM = DEEPEST - 0.5F;

    private Pressure() {
    }

    public static float at(Level level, double y) {
        if (level.dimension() != Level.END)
            return 0;
        return 1 + (DEEPEST - 1) * Mth.clamp((float) (y / Depth.BOTTOM), 0, 1);
    }

    /** The strength of the vacuum where the void pulls so hard: whole numbers, each from the depth where it is reached. */
    public static int strength(float pull) {
        return pull >= BOTTOM ? Held.BOTTOM : (int) pull;
    }

    /** Below the islands. */
    public static boolean inVoid(Level level, double y) {
        return level.dimension() == Level.END && y < 0;
    }
}
