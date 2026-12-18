package io.github.soryyyn.elsewhere.client.ruins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.gullet.GloamRenderTypes;
import io.github.soryyyn.elsewhere.ruins.UpwellBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What stands on an Upwell: a braid of light that always faces the camera, cogwheels of light that turn round it, and
 * the hole in the sky it goes up into, if nothing is in its way.
 */
public class UpwellRenderer implements BlockEntityRenderer<UpwellBlockEntity, UpwellRenderer.State> {
    private static final int VIEW_DISTANCE = 256;
    private static final float HALF_WIDE = 2.5f, GLOW_HALF_WIDE = 3.2f;
    private static final int GLOW = 0x3C6A48C4, GLOW_NEAR = 0x508BDCF7;
    private static final float TEAR = 5.5f, TEAR_TICKS = 30;
    /** The cogwheels: how high on the current, their radius, and how many of their teeth pass in a second. */
    private static final float[][] COGS = {{0.24f, 4.5f, 0.25f}, {0.5f, 7, -0.16f}, {0.76f, 3.4f, 0.33f}};

    public UpwellRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        int height;
        float time;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void extractRenderState(UpwellBlockEntity upwell, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(upwell, state, partialTick, camera, crumbling);
        state.height = upwell.height();
        state.time = upwell.getLevel() == null ? 0 : upwell.getLevel().getGameTime() % 1_000_000 + partialTick;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.height == 0)
            return;
        Vec3 from = camera.pos.subtract(state.blockPos.getX() + 0.5, 0, state.blockPos.getZ() + 0.5);
        double far = Math.max(0.01, Math.hypot(from.x, from.z));
        float rightX = (float) (from.z / far), rightZ = (float) (-from.x / far);
        float high = state.height;
        poseStack.pushPose();
        poseStack.translate(0.5f, 1, 0.5f);
        int tall = ARGB.color(255, Math.round(high * 255 / 64), 0, 0);
        collector.submitCustomGeometry(poseStack, RuinsRenderTypes.UPWELL, (pose, buffer) -> {
            // in parts, so that the fog is right along it
            for (float y = 0; y < high; y += 8)
                upright(pose, buffer, rightX, rightZ, HALF_WIDE, y, Math.min(y + 8, high), tall, HALF_WIDE, y,
                    Math.min(y + 8, high));
        });
        collector.submitCustomGeometry(poseStack, GloamRenderTypes.LIGHT, (pose, buffer) -> {
            glow(pose, buffer, rightX, rightZ, GLOW_HALF_WIDE, high, GLOW);
            glow(pose, buffer, rightX, rightZ, GLOW_HALF_WIDE * 0.4f, high, GLOW_NEAR);
        });
        boolean open = state.height >= ElsewhereConfig.UPWELL_BLOCKS;
        collector.submitCustomGeometry(poseStack, RuinsRenderTypes.TEAR, (pose, buffer) -> {
            if (open)
                flat(pose, buffer, high, TEAR + 0.3f * Mth.sin(state.time / TEAR_TICKS), 0, false);
            if (high > 16)
                for (float[] cog : COGS)
                    flat(pose, buffer, cog[0] * high, cog[1], Mth.positiveModulo(cog[2] * state.time / 20, 1), true);
        });
        poseStack.popPose();
    }

    /** The middle of a stretch of light is as bright all along it; it fades out at both ends. */
    private static void glow(PoseStack.Pose pose, VertexConsumer buffer, float rightX, float rightZ, float half, float high,
        int colour) {
        float end = Math.min(3, high / 2);
        upright(pose, buffer, rightX, rightZ, half, 0, end, colour, 1, -1, 0);
        upright(pose, buffer, rightX, rightZ, half, end, high - end, colour, 1, 0, 0);
        upright(pose, buffer, rightX, rightZ, half, high - end, high, colour, 1, 0, 1);
    }

    private static void upright(PoseStack.Pose pose, VertexConsumer buffer, float rightX, float rightZ, float half,
        float from, float to, int colour, float u, float v0, float v1) {
        corner(pose, buffer, -half * rightX, from, -half * rightZ, colour, -u, v0);
        corner(pose, buffer, half * rightX, from, half * rightZ, colour, u, v0);
        corner(pose, buffer, half * rightX, to, half * rightZ, colour, u, v1);
        corner(pose, buffer, -half * rightX, to, -half * rightZ, colour, -u, v1);
    }

    private static void flat(PoseStack.Pose pose, VertexConsumer buffer, float y, float radius, float turned, boolean cog) {
        float half = radius + 2;
        int colour = ARGB.color(255, Math.round(radius * 255 / 16), Math.round(turned * 255), cog ? 255 : 0);
        corner(pose, buffer, -half, y, -half, colour, -half, -half);
        corner(pose, buffer, half, y, -half, colour, half, -half);
        corner(pose, buffer, half, y, half, colour, half, half);
        corner(pose, buffer, -half, y, half, colour, -half, half);
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, int colour, float u,
        float v) {
        buffer.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
