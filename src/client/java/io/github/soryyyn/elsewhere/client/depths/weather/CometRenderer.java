package io.github.soryyyn.elsewhere.client.depths.weather;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soryyyn.elsewhere.depths.weather.Comet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector3f;

/** A tumbling block of crystal. Its trail is made of particles ({@link CometTrail}). */
public class CometRenderer extends EntityRenderer<Comet, CometRenderer.State> {
    public static class State extends EntityRenderState {
        private final MovingBlockRenderState block = new MovingBlockRenderState();
        private int colour;
        private float size;
    }

    public CometRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(Comet comet, Frustum frustum, double x, double y, double z, float partialTicks) {
        return true;
    }

    @Override
    public void extractRenderState(Comet comet, State state, float partialTicks) {
        super.extractRenderState(comet, state, partialTicks);
        state.colour = comet.crystal().colour;
        state.size = comet.size();
        state.block.blockState = comet.crystal().block();
        state.block.blockPos = comet.blockPosition();
        if (comet.level() instanceof ClientLevel level) {
            state.block.cardinalLighting = level.cardinalLighting();
            state.block.lightEngine = level.getLightEngine();
        }
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poses, collector, camera);
        Vector3f head = new Vector3f((float) (state.x - camera.pos.x), (float) (state.y + state.size / 2 - camera.pos.y), (float) (state.z - camera.pos.z));
        poses.pushPose();
        poses.translate(0, state.size / 2, 0);
        poses.scale(state.size, state.size, state.size);
        poses.rotateDegrees(Axis.YP, state.ageInTicks * 8 / state.size);
        poses.rotateDegrees(Axis.XP, state.ageInTicks * 11 / state.size);
        poses.translate(-0.5, -0.5, -0.5);
        collector.submitMovingBlock(poses, state.block, 0);
        poses.popPose();
        poses.pushPose();
        // the light is seen from the camera, but this is drawn from the comet
        poses.translate(-(state.x - camera.pos.x), -(state.y - camera.pos.y), -(state.z - camera.pos.z));
        collector.submitCustomGeometry(poses, Streaks.LIGHT, (pose, buffer) -> Streaks.glow(pose, buffer, head, 0.9f + 1.5f * state.size, state.colour, 0.4f));
        poses.popPose();
    }
}
