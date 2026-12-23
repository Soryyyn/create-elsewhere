package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The piece of a vacuum line that the void is about to cave in: it shakes, harder and harder. */
public class VacuumLineRenderer implements BlockEntityRenderer<VacuumLineBlockEntity, VacuumLineRenderer.State> {
    /** The most blocks it shakes to a side when it starts, and when it caves in. */
    private static final float STARTS = 0.01F, ENDS = 0.09F;

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(VacuumLineBlockEntity line, Vec3 camera) {
        return line.strain() > 0 && BlockEntityRenderer.super.shouldRender(line, camera);
    }

    @Override
    public void extractRenderState(VacuumLineBlockEntity line, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(line, state, partialTick, camera, crumbling);
        float strain = line.shakes(partialTick);
        state.far = Mth.lerp(strain * strain, STARTS, ENDS);
        state.time = AnimationTickHolder.getRenderTime(line.getLevel());
        state.block.blockState = line.getBlockState();
        state.block.blockPos = state.block.randomSeedPos = line.getBlockPos();
        if (line.getLevel() instanceof ClientLevel level) {
            state.block.cardinalLighting = level.cardinalLighting();
            state.block.lightEngine = level.getLightEngine();
        }
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        stack.pushPose();
        stack.translate(state.far * Mth.sin(state.time * 5.3F), state.far * Mth.sin(state.time * 6.1F + 2) / 3, state.far * Mth.sin(state.time * 4.7F + 1));
        collector.submitMovingBlock(stack, state.block, 0);
        stack.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private final MovingBlockRenderState block = new MovingBlockRenderState();
        private float far, time;
    }
}
