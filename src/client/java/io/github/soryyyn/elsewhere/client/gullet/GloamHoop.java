package io.github.soryyyn.elsewhere.client.gullet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/**
 * A square ring in the air round a package, flat like the rings on the pool.
 *
 * @param middle in blocks
 * @param inside from its middle to its inner side, in pixels
 * @param wide   how wide its line is, in pixels
 */
record GloamHoop(Vector3f middle, float inside, float wide, int colour) {
    void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        float in = inside, out = inside + wide;
        bar(pose, buffer, -out, -out, out, -in);
        bar(pose, buffer, -out, in, out, out);
        bar(pose, buffer, -out, -in, -in, in);
        bar(pose, buffer, in, -in, out, in);
    }

    private void bar(PoseStack.Pose pose, VertexConsumer buffer, float x0, float z0, float x1, float z1) {
        corner(pose, buffer, x0, z0);
        corner(pose, buffer, x0, z1);
        corner(pose, buffer, x1, z1);
        corner(pose, buffer, x1, z0);
    }

    private void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float z) {
        buffer.addVertex(pose, middle.x + x / 16, middle.y, middle.z + z / 16).setColor(colour).setUv(0.5f, 0.5f)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
