package io.github.soryyyn.elsewhere.client.anchor;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What one sees in the round rift under a package that came to a player: a hole in the floor with ledges that wind down
 * to the stars at its bottom, and light running round its edge. The hole is only drawn on the floor, in pixels as large
 * as a block's: each pixel shows what the line from the camera through it would meet further down.
 */
final class PlayerRiftPool {
    /** The radius of the open hole, in pixels, that the ledges are made for. */
    static final float FULL = 15;
    /** No pixel. */
    static final int CLEAR = 0;

    /**
     * A ledge round the hole.
     *
     * @param depth  under the floor, in pixels
     * @param hole   how wide the hole in it is, in pixels
     * @param arms   of the swirl its inner edge is cut into
     * @param speed  in turns a tick
     * @param lip    the colour of that edge
     */
    private record Ledge(float depth, float hole, int arms, float speed, int colour, int lip) {
    }

    private static final Ledge[] LEDGES = {
        new Ledge(1.5f, 12.5f, 5, 0.006f, 0xFF2B195B, 0xFF52309E),
        new Ledge(4, 10, 4, 0.009f, 0xFF231747, 0xFF3D2482),
        new Ledge(8, 7.5f, 3, 0.013f, 0xFF1B1433, 0xFF2B195B),
        new Ledge(13, 5, 3, 0.018f, 0xFF151026, 0xFF231747)};
    private static final float BOTTOM = 22, CUT = 2.6f, WIND = 0.055f;
    private static final int BLACK = 0xFF0F0C18;
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};
    private static final int RIM = 0xFF52309E, RIM_DARK = 0xFF3D2482;
    /** The lights on the rim: how long they are, in turns, and how fast, in turns a tick. */
    private static final float LIGHT = 0.2f, LIGHT_SPEED = 0.022f;
    /** One in this many pixels of the bottom is a star. */
    private static final int STAR_EVERY = 26;
    /** Below this the camera would look along the floor, and the hole would be all wall. */
    private static final float LOWEST_CAMERA = 8;

    private final float radius, time;
    private final Vec3 camera;
    private final int seed;

    /**
     * @param radius of the hole now, in pixels
     * @param camera from the middle of the hole, in pixels
     * @param seed   picks the lights' colours
     */
    PlayerRiftPool(float radius, float time, Vec3 camera, int seed) {
        this.radius = radius;
        this.time = time;
        this.camera = camera;
        this.seed = seed;
    }

    /** The colour of the pixel whose middle is at x, z from the middle of the hole, or {@link #CLEAR}. */
    int colour(float x, float z) {
        float out = Mth.sqrt(x * x + z * z);
        if (out > radius)
            return CLEAR;
        if (out > radius - 1.1f)
            return rim(turn(x, z));
        float open = radius / FULL, steep = 1 / (float) Math.max(LOWEST_CAMERA, camera.y);
        for (Ledge ledge : LEDGES) {
            float down = ledge.depth * open * steep;
            float u = x + (float) (x - camera.x) * down, v = z + (float) (z - camera.z) * down;
            float from = Mth.sqrt(u * u + v * v) / open;
            float arm = Mth.frac(ledge.arms * (turn(u, v) + from * WIND - time * ledge.speed));
            float past = from - ledge.hole + CUT * (2 * arm - 1);
            if (past > 0)
                return past < 1.1f ? ledge.lip : ledge.colour;
        }
        float down = BOTTOM * open * steep;
        return bottom(Mth.floor(x + (x - camera.x) * down), Mth.floor(z + (z - camera.z) * down));
    }

    private static float turn(float x, float z) {
        return (float) (Math.atan2(z, x) / Mth.TWO_PI);
    }

    /** Two lights chase each other round the rim, each fading towards its tail. */
    private int rim(float turn) {
        int dark = Mth.frac(turn * 7 - time * 0.01f) < 0.5f ? RIM : RIM_DARK;
        for (int light = 0; light < 2; light++) {
            float behind = Mth.frac(time * LIGHT_SPEED + light * 0.5f - turn);
            if (behind < LIGHT)
                return ARGB.srgbLerp(behind / LIGHT, STREAKS[Math.floorMod(seed + light * 2, STREAKS.length)], dark);
        }
        return dark;
    }

    private int bottom(int x, int z) {
        int star = Math.floorMod(Mth.murmurHash3Mixer(x * 7919 + z * 104729 + seed), STAR_EVERY * STREAKS.length);
        if (star >= STREAKS.length)
            return BLACK;
        float shine = 0.65f + 0.35f * Mth.sin(time * 0.15f + x * 2 + z);
        return ARGB.srgbLerp(shine, BLACK, STREAKS[star]);
    }
}
