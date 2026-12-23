package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soryyyn.elsewhere.depths.pressure.Rubble;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** A block that tumbles into a Charge, smaller the nearer it is. */
public class RubbleRenderer extends EntityRenderer<Rubble, RubbleRenderer.State> {
    public static class State extends EntityRenderState {
        private final MovingBlockRenderState block = new MovingBlockRenderState();
        private float gone;
        private int turns;
    }

    public RubbleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Rubble rubble, State state, float partialTicks) {
        super.extractRenderState(rubble, state, partialTicks);
        state.gone = rubble.gone(partialTicks);
        state.turns = rubble.getId() % 5 - 2;
        state.block.blockState = rubble.block();
        state.block.blockPos = rubble.blockPosition();
        state.block.randomSeedPos = rubble.blockPosition();
        if (rubble.level() instanceof ClientLevel level) {
            state.block.cardinalLighting = level.cardinalLighting();
            state.block.lightEngine = level.getLightEngine();
        }
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poses, collector, camera);
        float size = 1 - 0.75F * state.gone;
        poses.pushPose();
        poses.translate(0, 0.5, 0);
        poses.scale(size, size, size);
        poses.rotateDegrees(Axis.YP, state.gone * 90 * state.turns);
        poses.rotateDegrees(Axis.XP, state.gone * 70 * state.turns);
        poses.translate(-0.5, -0.5, -0.5);
        collector.submitMovingBlock(poses, state.block, 0);
        poses.popPose();
    }
}
