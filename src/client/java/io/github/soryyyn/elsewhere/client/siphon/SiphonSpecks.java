package io.github.soryyyn.elsewhere.client.siphon;

import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The specks at a Gloam Siphon, in pixels, for one that stands with its exit down (its height is from 0 at the exit to 32
 * at the entry). They follow from the time alone: they aren't particles, as those can't follow a Siphon that lies down.
 */
final class SiphonSpecks {
    /** The faces of the Gloam. */
    static final float GLOAM_LOW = 12, GLOAM_HIGH = 20;
    /** From the middle of the Gloam to its side. */
    static final float GLOAM_HALF = 6;
    static final int WHITE = 0xFFFFFFFF;
    private static final int[] VIOLETS = {0xFF3D2482, 0xFF52309E, 0xFF45206E},
        STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};
    private static final int IDLE = 20, CIRCLING = 34, DROPLETS = 26;
    private static final int IDLE_TICKS = 80, CIRCLING_TICKS = 40, DROPLET_TICKS = 20;

    /**
     * @param half   half as wide as it is
     * @param liquid whether it is a bit of the liquid and not of Gloam
     * @param dark   how much the Gloam has darkened it, from 0 to 1
     */
    record Speck(Vector3f at, float half, int colour, boolean liquid, float dark) {
    }

    private SiphonSpecks() {
    }

    private static float part(Random random, float time, int life) {
        return Mth.positiveModulo(time + random.nextInt(life), life) / life;
    }

    private static Vector3f round(float angle, float out, float height) {
        return new Vector3f(8 + out * Mth.cos(angle), height, 8 + out * Mth.sin(angle));
    }

    private static int colour(Random random, int i) {
        return i % 6 == 0 ? STREAKS[random.nextInt(STREAKS.length)] : VIOLETS[i % VIOLETS.length];
    }

    /** A few slow specks of Gloam that go into the funnel and come out of the spout: which end is which. */
    static List<Speck> idle(GloamSiphonBlockEntity siphon, float time, float shown) {
        Random random = new Random(siphon.getBlockPos().asLong());
        List<Speck> specks = new ArrayList<>();
        for (int i = 0; i < IDLE; i++) {
            float t = part(random, time, IDLE_TICKS), angle = random.nextFloat() * Mth.TWO_PI;
            float half = 0.4f + random.nextFloat() * 0.25f, off = random.nextFloat();
            boolean in = i % 2 == 1;
            float height = in ? 35 - 15 * (float) Math.pow(t, 1.3) : GLOAM_LOW - 15 * (float) Math.pow(t, 1.2);
            float out = in ? 4.5f - 2 * t + off : 1.2f + off * 1.5f;
            specks.add(new Speck(round(angle, out, height), half * shown * Math.min(1, Math.min(6 * t, 5 * (1 - t))),
                colour(random, i), false, 0));
        }
        return specks;
    }

    /** Specks circling on the face of the Gloam that the liquid goes through, and droplets of the liquid off it. */
    static List<Speck> flowing(GloamSiphonBlockEntity siphon, boolean sends, float time, float shown) {
        Random random = new Random(siphon.getBlockPos().asLong());
        float face = sends ? GLOAM_HIGH : GLOAM_LOW, away = sends ? 1 : -1;
        List<Speck> specks = new ArrayList<>();
        for (int i = 0; i < CIRCLING; i++) {
            float t = part(random, time, CIRCLING_TICKS), angle = random.nextFloat() * Mth.TWO_PI + 2.4f * t;
            specks.add(new Speck(round(angle, GLOAM_HALF + 0.5f - (GLOAM_HALF - 1.2f) * t,
                face + away * (0.5f + 1.6f * Mth.sin(Mth.PI * t))), 0.34f * (1 - 0.5f * t) * shown, colour(random, i),
                false, 0));
        }
        for (int i = 0; i < DROPLETS; i++) {
            float t = part(random, time, DROPLET_TICKS), angle = random.nextFloat() * Mth.TWO_PI;
            float reach = 1.2f + random.nextFloat() * 1.8f, high = 2 + random.nextFloat() * 3;
            float half = 0.25f + random.nextFloat() * 0.25f;
            float height = sends ? face + high * 4 * t * (1 - t) : face - 2 * t - 9 * t * t;
            float dark = sends ? Math.max(0, t * 1.5f - 0.5f) : Math.max(0, 1 - t * 2);
            specks.add(new Speck(round(angle, 2.7f + (sends ? reach : reach * 0.4f) * t, height), half * shown, WHITE, true,
                dark));
        }
        return specks;
    }
}
