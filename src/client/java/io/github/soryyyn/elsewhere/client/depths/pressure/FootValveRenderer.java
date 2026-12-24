package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The cube of Stabilized Matter in a Foot Valve, which turns the faster the more it pulls. */
public class FootValveRenderer implements BlockEntityRenderer<FootValveBlockEntity, FootValveRenderer.State> {
    private static final PartialModel CORE = PartialModel.of(CreateElsewhere.asResource("block/foot_valve/core"));

    /** Loads the class, so the model is known before the models load. */
    static void init() {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FootValveBlockEntity valve, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(valve, state, crumbling));
        state.turn = valve.turn(partialTick);
        state.core = CachedBuffers.partial(CORE, valve.getBlockState()).cardinalLighting(lighting).light(state.lightCoords).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        stack.pushPose();
        stack.translate(0.5F, 0, 0.5F);
        stack.rotateDegrees(Axis.YP, state.turn);
        stack.translate(-0.5F, 0, -0.5F);
        state.core.submit(RenderTypes.cutoutMovingBlock(), stack, collector);
        stack.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private SuperByteBufferRenderState core;
        private float turn;
    }
}
