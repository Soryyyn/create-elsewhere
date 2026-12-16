package io.github.soryyyn.elsewhere.client.tether;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The pool under a package that came to a player, as the one in a Gloam Gullet: square, level, with the same swirl and
 * the same rings running over it. It is laid over the blocks of the floor, each at its own height.
 *
 * @param half   from the middle to the edge, in whole pixels
 * @param rising the ticks the package has been on its way out
 * @param seed   picks the colour of the ring that has one
 */
record TetherPool(int half, float rising, int seed, Floor floor) {
    private static final float OVER_FLOOR = 0.01f, OVER_POOL = 0.004f;
    private static final int EDGE = 0xFF52309E, RING = 0xFF6A48C4, DARK = 0xFF151026;
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};
    /** When the rings set off, as in a Gloam Gullet, which of them is in colour, and how long each runs. */
    private static final int[] RINGS = {1, 12, 16, 20};
    private static final int COLOURED = 1, RING_TICKS = 16;

    /** The floor round the pool's middle. */
    interface Floor {
        /** How high it is over the middle, in blocks, or NaN where there is none. Takes pixels from the middle. */
        float at(float x, float z);

        /** The next edge between two blocks after x or z, in pixels from the middle. */
        float edgeAfter(float at, boolean alongX);
    }

    void drawSwirl(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite swirl) {
        lay(pose, buffer, swirl, -1, 0, -half, -half, half, half);
    }

    void drawLines(PoseStack.Pose pose, VertexConsumer buffer) {
        ring(pose, buffer, half, EDGE, OVER_POOL);
        for (int n = 0; n < RINGS.length; n++) {
            float done = (rising - RINGS[n]) / RING_TICKS, left = 1 - done;
            if (done < 0 || done >= 1)
                continue;
            int colour = n == COLOURED ? STREAKS[Math.floorMod(seed, STREAKS.length)] : RING;
            ring(pose, buffer, Mth.lerp(1 - left * left, 2, half - 1), ARGB.srgbLerp(left, DARK, colour), OVER_POOL * (n + 2));
        }
    }

    private void ring(PoseStack.Pose pose, VertexConsumer buffer, float out, int colour, float over) {
        float in = out - 1;
        lay(pose, buffer, null, colour, over, -out, -out, out, -in);
        lay(pose, buffer, null, colour, over, -out, in, out, out);
        lay(pose, buffer, null, colour, over, -out, -in, -in, in);
        lay(pose, buffer, null, colour, over, in, -in, out, in);
    }

    /** Lays a rectangle over the floor, cut at the edges of the blocks under it. */
    private void lay(PoseStack.Pose pose, VertexConsumer buffer, @Nullable TextureAtlasSprite swirl, int colour, float over,
        float fromX, float fromZ, float toX, float toZ) {
        for (float x = fromX, nextX; x < toX; x = nextX) {
            nextX = Math.min(toX, floor.edgeAfter(x, true));
            for (float z = fromZ, nextZ; z < toZ; z = nextZ) {
                nextZ = Math.min(toZ, floor.edgeAfter(z, false));
                float y = floor.at((x + nextX) / 2, (z + nextZ) / 2) + OVER_FLOOR + over;
                if (Float.isNaN(y))
                    continue;
                corner(pose, buffer, swirl, colour, x, y, z);
                corner(pose, buffer, swirl, colour, x, y, nextZ);
                corner(pose, buffer, swirl, colour, nextX, y, nextZ);
                corner(pose, buffer, swirl, colour, nextX, y, z);
            }
        }
    }

    /** The swirl is the Gullet's, 48 pixels wide, of which the pool shows the middle. */
    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, @Nullable TextureAtlasSprite swirl, int colour, float x,
        float y, float z) {
        float u = 0.5f + x / 48, v = 0.5f + z / 48;
        buffer.addVertex(pose, x / 16, y, z / 16).setColor(colour)
            .setUv(swirl == null ? u : swirl.getU(u), swirl == null ? v : swirl.getV(v))
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
