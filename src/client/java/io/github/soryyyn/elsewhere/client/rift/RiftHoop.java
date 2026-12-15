package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/**
 * A square ring in the air round a package, as bright as the rings on the pool.
 *
 * @param middle in blocks
 * @param inside from its middle to its inner side, in pixels
 * @param thick  in pixels
 */
record RiftHoop(Vector3f middle, float inside, float thick, int colour) {
    void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        float in = inside, out = inside + thick;
        bar(pose, buffer, -out, -out, out, -in);
        bar(pose, buffer, -out, in, out, out);
        bar(pose, buffer, -out, -in, -in, in);
        bar(pose, buffer, in, -in, out, in);
    }

    private void bar(PoseStack.Pose pose, VertexConsumer buffer, float x0, float z0, float x1, float z1) {
        float low = -thick / 2, top = thick / 2;
        face(pose, buffer, 1, x0, top, z0, x0, top, z1, x1, top, z1, x1, top, z0);
        face(pose, buffer, 0.6f, x0, low, z0, x1, low, z0, x1, low, z1, x0, low, z1);
        face(pose, buffer, 0.85f, x1, top, z0, x1, low, z0, x0, low, z0, x0, top, z0);
        face(pose, buffer, 0.85f, x0, top, z1, x0, low, z1, x1, low, z1, x1, top, z1);
        face(pose, buffer, 0.72f, x0, top, z0, x0, low, z0, x0, low, z1, x0, top, z1);
        face(pose, buffer, 0.72f, x1, top, z1, x1, low, z1, x1, low, z0, x1, top, z0);
    }

    private void face(PoseStack.Pose pose, VertexConsumer buffer, float shade, float... corners) {
        for (int n = 0; n < corners.length; n += 3)
            buffer.addVertex(pose, middle.x + corners[n] / 16, middle.y + corners[n + 1] / 16, middle.z + corners[n + 2] / 16)
                .setColor(ARGB.scaleRGB(colour, shade)).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
