package io.github.soryyyn.elsewhere.depths.pressure;

import java.util.Arrays;

/** The strengths that were brought to a holder within the last half second, whether it took them or not ({@link PressureHolder#brought}). */
public final class Brought {
    private static final int LATELY = 10;
    private final long[] last = new long[Held.BOTTOM + 1];

    public Brought() {
        Arrays.fill(last, -LATELY - 1);
    }

    public void bring(int strength, long now) {
        last[strength] = now;
    }

    public boolean lately(int strength, long now) {
        return now - last[strength] <= LATELY;
    }

    /** What only comes to a machine that needs vacuum of that strength: the strongest of the others, 0 if there is none or the right one comes too. */
    public int wrongFor(int needs, long now) {
        return needs == 0 || lately(needs, now) ? 0 : otherThan(needs, now);
    }

    /** The strongest of the others, 0 if there was none or only a regulator that is shut. */
    public int otherThan(int strength, long now) {
        for (int other = Held.BOTTOM; other > 0; other--)
            if (other != strength && lately(other, now))
                return other;
        return 0;
    }
}
