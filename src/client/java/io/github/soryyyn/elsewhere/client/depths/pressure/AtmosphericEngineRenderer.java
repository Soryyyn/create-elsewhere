package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The crank, rod and piston of an Atmospheric Engine, where Flywheel does not draw them. */
public class AtmosphericEngineRenderer implements BlockEntityRenderer<AtmosphericEngineBlockEntity, AtmosphericEngineRenderer.State> {
    public AtmosphericEngineRenderer(Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AtmosphericEngineBlockEntity engine, State state, float partialTicks, Vec3 cameraPosition,
        @Nullable CrumblingOverlay breakProgress) {
        Level level = SmartBlockEntityRenderer.extractBase(engine, state, breakProgress);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState block = engine.getBlockState();
        state.facing = block.getValue(BlockStateProperties.FACING);
        state.angle = AtmosphericEngineRig.angle(engine);
        state.crank = part(AtmosphericEngineRig.CRANK, block, lighting, state.lightCoords);
        state.rod = part(AtmosphericEngineRig.ROD, block, lighting, state.lightCoords);
        state.piston = part(AtmosphericEngineRig.PISTON, block, lighting, state.lightCoords);
    }

    private static SuperByteBufferRenderState part(PartialModel model, BlockState block, @Nullable CardinalLighting lighting, int light) {
        return CachedBuffers.partial(model, block).cardinalLighting(lighting).light(light).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
        if (state.crank == null || state.rod == null || state.piston == null)
            return;
        matrices.pushPose();
        AtmosphericEngineRig.crank(matrices, state.facing, state.angle);
        state.crank.submit(matrices, queue);
        matrices.popPose();
        matrices.pushPose();
        AtmosphericEngineRig.rod(matrices, state.facing, state.angle);
        state.rod.submit(matrices, queue);
        matrices.popPose();
        matrices.pushPose();
        AtmosphericEngineRig.piston(matrices, state.facing, state.angle);
        state.piston.submit(matrices, queue);
        matrices.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private Direction facing = Direction.NORTH;
        private float angle;
        private @Nullable SuperByteBufferRenderState crank;
        private @Nullable SuperByteBufferRenderState rod;
        private @Nullable SuperByteBufferRenderState piston;
    }
}
