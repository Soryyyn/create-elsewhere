package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The Gloam of a pool rising round its middle, in columns: a ring with three arms that turn with the pool, or a hill
 * when the ring is closed. Dark outside, lit from the middle inside.
 *
 * @param middle of the pool's surface, in blocks
 * @param radius of the ring, in pixels
 * @param height of its arms, in pixels
 * @param thick  how thick the ring is, in pixels
 * @param turned how far the arms have turned, in radians
 * @param reach  how far out the pool goes, in pixels
 */
record RiftWave(Vector3f middle, float radius, float height, float thick, float turned, float reach) {
    /** The side of a column, in pixels. */
    private static final int COLUMN = 2;
    private static final int ARMS = 3;
    /** The light on a side changes every so many pixels. */
    private static final int BAND = 2;
    /** How much lower the ring is between the arms, and how far they lag behind further out, in radians a pixel. */
    private static final float GAPS = 0.55f, TWIST = 0.13f;
    private static final int[] DARK = {0xFF0F0C18, 0xFF151026, 0xFF1B1433, 0xFF231747, 0xFF2B195B};
    private static final int CREST = 0xFF3D2482, TIP = 0xFF6A48C4, LIT = 0xFF7A4FE0;

    void submit(PoseStack poseStack, SubmitNodeCollector collector) {
        if (height >= 1)
            collector.submitCustomGeometry(poseStack, RiftRenderTypes.PLAIN, this::draw);
    }

    private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        int out = Mth.ceil(reach / COLUMN);
        for (int i = -out; i < out; i++)
            for (int k = -out; k < out; k++) {
                int top = top(i, k);
                if (top <= 0)
                    continue;
                float x0 = i * COLUMN, x1 = x0 + COLUMN, z0 = k * COLUMN, z1 = z0 + COLUMN;
                face(pose, buffer, colour(top), x0, top, z0, x0, top, z1, x1, top, z1, x1, top, z0);
                side(pose, buffer, top, top(i, k - 1), 0.86f, x1, z0, x0, z0);
                side(pose, buffer, top, top(i, k + 1), 0.86f, x0, z1, x1, z1);
                side(pose, buffer, top, top(i - 1, k), 0.72f, x0, z0, x0, z1);
                side(pose, buffer, top, top(i + 1, k), 0.72f, x1, z1, x1, z0);
            }
    }

    /** How high the column is, in whole pixels. */
    private int top(int i, int k) {
        float x = (i + 0.5f) * COLUMN, z = (k + 0.5f) * COLUMN, out = Mth.sqrt(x * x + z * z);
        if (out > reach)
            return 0;
        float off = (out - radius) / thick;
        float arm = 0.5f + 0.5f * Mth.cos(ARMS * ((float) Math.atan2(z, x) - turned) + TWIST * ARMS * out);
        float gaps = GAPS * Math.min(1, radius / 6);
        return Mth.floor(height * (float) Math.exp(-off * off) * (1 - gaps * (1 - arm)));
    }

    /** Lighter the higher it is, and bright at the tips of the arms. */
    private int colour(int top) {
        float up = top / Math.max(6, height);
        return up > 0.93f ? TIP : up > 0.8f ? CREST : DARK[Mth.clamp((int) (up / 0.8f * DARK.length), 0, DARK.length - 1)];
    }

    /** The side of a column that shows over its neighbour. The light inside is brightest at the pool. */
    private void side(PoseStack.Pose pose, VertexConsumer buffer, int top, int neighbour, float shade, float x0, float z0,
        float x1, float z1) {
        if (neighbour >= top)
            return;
        float length = Mth.sqrt((x0 + x1) * (x0 + x1) + (z0 + z1) * (z0 + z1)) * COLUMN;
        float inward = Math.max(0, ((x0 + x1) * (z1 - z0) - (z0 + z1) * (x1 - x0)) / length);
        for (int low = neighbour; low < top; low = Math.min(top, low + BAND)) {
            int high = Math.min(top, low + BAND);
            float lit = inward * Math.min(1, radius / 5) * (1 - 0.75f * low / Math.max(height, 1));
            int colour = ARGB.srgbLerp(lit, ARGB.scaleRGB(high == top ? colour(top) : DARK[1], shade), LIT);
            face(pose, buffer, colour, x0, high, z0, x0, low, z0, x1, low, z1, x1, high, z1);
        }
    }

    private void face(PoseStack.Pose pose, VertexConsumer buffer, int colour, float... corners) {
        for (int n = 0; n < corners.length; n += 3)
            buffer.addVertex(pose, middle.x + corners[n] / 16, middle.y + corners[n + 1] / 16, middle.z + corners[n + 2] / 16)
                .setColor(colour).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
