package io.github.soryyyn.elsewhere.client.lost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.lost.PhasedBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The block that a ghost was, faintly. */
public class PhasedBlockRenderer implements BlockEntityRenderer<PhasedBlockEntity, PhasedBlockRenderer.State> {
    private static final int FAINT = 0x38B4FFE0;

    public static class State extends BlockEntityRenderState {
        private @Nullable SuperByteBufferRenderState was;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PhasedBlockEntity phased, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        SmartBlockEntityRenderer.extractBase(phased, state, crumbling);
        state.was = phased.was().isAir() ? null : CachedBuffers.block(phased.was()).color(FAINT).light(state.lightCoords).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector queue, CameraRenderState camera) {
        if (state.was != null)
            state.was.submit(RenderTypes.translucentMovingBlock(), poses, queue);
    }
}
