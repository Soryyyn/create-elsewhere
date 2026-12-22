package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The gauges of a receiver, drawn by its controller: one on each side, in the middle of a tank's lowest blocks, like the
 * gauges of Create's boiler. A lone receiver's dials are in its block model, so it only needs their needles.
 */
public class VacuumReceiverRenderer implements BlockEntityRenderer<VacuumReceiverBlockEntity, GaugeRenderer.State> {
    public VacuumReceiverRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public GaugeRenderer.State createRenderState() {
        return new GaugeRenderer.State();
    }

    @Override
    public void extractRenderState(VacuumReceiverBlockEntity receiver, GaugeRenderer.State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(receiver, state, crumbling);
        state.parts.clear();
        BlockState block = receiver.getBlockState();
        if (!receiver.isController())
            return;
        boolean lone = receiver.blocks() <= 1;
        int width = receiver.getWidth(), across = (width - 1) / 2;
        float turned = Gauge.needle(receiver, partialTick);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockPos[] fronts = {state.blockPos.offset(across, 0, -1), state.blockPos.offset(-1, 0, across),
            state.blockPos.offset(across, 0, width), state.blockPos.offset(width, 0, across)};
        for (int quarter = 0; quarter < 4; quarter++) {
            int light = SmartBlockEntityRenderer.getLightCoords(level, fronts[quarter]);
            if (!lone)
                state.parts.add(Gauge.on(Gauge.DIAL, block, quarter, width / 2F, 0).cardinalLighting(lighting).light(light).extractRenderState());
            state.parts.add(Gauge.point(Gauge.on(lone ? Gauge.NEEDLE : Gauge.LONG_NEEDLE, block, quarter, width / 2F, 0), turned)
                .cardinalLighting(lighting).light(light).extractRenderState());
        }
    }

    @Override
    public void submit(GaugeRenderer.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : state.parts)
            part.submit(RenderTypes.cutoutMovingBlock(), poseStack, collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
