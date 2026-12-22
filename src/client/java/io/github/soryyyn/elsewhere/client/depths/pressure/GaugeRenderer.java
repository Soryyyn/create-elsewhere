package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the needles on the gauges of a one-block holder. Its dials are in its block model. */
public class GaugeRenderer<T extends SmartBlockEntity> implements BlockEntityRenderer<T, GaugeRenderer.State> {
    private final float height, front;

    /** The middle of the dials above the ground, and how far they are set back from the block's sides, in pixels. */
    public GaugeRenderer(float height, float front) {
        this.height = height;
        this.front = front;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T holder, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(holder, state, crumbling));
        state.parts.clear();
        Gauge.needles(state.parts, holder.getBlockState(), Gauge.needle(holder, partialTick), height, front, lighting, state.lightCoords);
        addParts(holder, state, partialTick, lighting);
    }

    /** What else of the block moves. */
    protected void addParts(T holder, State state, float partialTick, @Nullable CardinalLighting lighting) {
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : state.parts)
            part.submit(RenderTypes.cutoutMovingBlock(), stack, collector);
    }

    public static class State extends BlockEntityRenderState {
        public final List<SuperByteBufferRenderState> parts = new ArrayList<>();
    }
}
