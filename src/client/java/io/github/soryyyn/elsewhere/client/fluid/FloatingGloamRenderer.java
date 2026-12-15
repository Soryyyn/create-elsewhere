package io.github.soryyyn.elsewhere.client.fluid;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.fluid.FloatingGloam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** A block of Gloam floating away ({@link FloatingGloam}): as big as the source block was drawn, until it shrinks. */
public class FloatingGloamRenderer extends EntityRenderer<FloatingGloam, FloatingGloamRenderer.State> {
    /** A source hangs from the top of its block and is 8/9 of it high. */
    private static final float SURFACE = 1 / 9f;

    public FloatingGloamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends EntityRenderState {
        public float rise;
        public float size;
        public @Nullable FluidRenderState gloam;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FloatingGloam gloam, State state, float partialTick) {
        super.extractRenderState(gloam, state, partialTick);
        state.rise = gloam.rise(partialTick);
        state.size = gloam.size(partialTick);
        state.gloam = state.size <= 0 ? null : FluidRenderHelper.extractFluidRenderState(
            gloam.level() instanceof BlockAndTintGetter getter ? getter : null, gloam.blockPosition(),
            Minecraft.getInstance().getModelManager().getFluidStateModelSet(), ElsewhereFluids.GLOAM,
            DataComponentPatch.EMPTY, 0, SURFACE, 0, 1, 1, 1, state.lightCoords, true, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.gloam == null)
            return;
        poseStack.pushPose();
        poseStack.translate(0, state.rise + 0.5f, 0);
        poseStack.scale(state.size, state.size, state.size);
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        state.gloam.submit(poseStack, collector);
        poseStack.popPose();
    }

    @Override
    protected AABB getBoundingBoxForCulling(FloatingGloam gloam, float partialTick) {
        return super.getBoundingBoxForCulling(gloam, partialTick).move(0, gloam.rise(partialTick), 0);
    }
}
