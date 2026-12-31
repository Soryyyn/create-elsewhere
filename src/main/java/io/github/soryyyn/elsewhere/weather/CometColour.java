package io.github.soryyyn.elsewhere.weather;

import net.minecraft.util.RandomSource;

/** The colours comets glow in, those of the streaks in Unstable Matter. */
public enum CometColour {
    BLUE(6, 0x6FB8FF), APRICOT(3, 0xF3AF7B), MINT(1, 0x81F7B0);

    private static final int ALL = 10;
    private final int often;
    public final int rgb;

    CometColour(int often, int rgb) {
        this.often = often;
        this.rgb = rgb;
    }

    public static CometColour random(RandomSource random) {
        int left = random.nextInt(ALL);
        for (CometColour colour : values())
            if ((left -= colour.often) < 0)
                return colour;
        return BLUE;
    }
}
