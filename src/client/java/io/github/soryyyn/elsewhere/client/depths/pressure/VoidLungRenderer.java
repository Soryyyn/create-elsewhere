package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Void Lung's bellows, sucked in the further the harder it pulls, and the needle of its gauge. Modelled with the output up
 * and the dial below (tools/pressure_models.py), and turned the way its blockstate turns the plates.
 */
public class VoidLungRenderer implements BlockEntityRenderer<VoidLungBlockEntity, VoidLungRenderer.State> {
    private static final PartialModel BELLOWS = model("bellows"), TORN = model("bellows_cracked");
    /** How much narrower the bellows are at the bottom of the void. */
    private static final float SUCKED_IN = 0.28F;

    public VoidLungRenderer(Context context) {
    }

    /** Loads the class, so the bellows are known before the models load. */
    static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/void_lung/" + name));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VoidLungBlockEntity lung, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(lung, state, crumbling));
        BlockState block = lung.getBlockState();
        state.facing = block.getValue(VoidLungBlock.FACING);
        state.width = 1 - SUCKED_IN * Gauge.pull(lung, partialTick);
        state.bellows = CachedBuffers.partial(block.getValue(VoidLungBlock.STRAINED) ? TORN : BELLOWS, block).cardinalLighting(lighting)
            .light(state.lightCoords).extractRenderState();
        state.needle = Gauge.point(CachedBuffers.partial(Gauge.LONG_NEEDLE, block), Gauge.needle(lung, partialTick)).cardinalLighting(lighting)
            .light(state.lightCoords).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        stack.pushPose();
        AtmosphericEngineRig.face(stack, state.facing);
        stack.translate(0.5F, 0.5F, 0.5F);
        stack.pushPose();
        stack.scale(state.width, 1, state.width);
        stack.translate(-0.5F, -0.5F, -0.5F);
        state.bellows.submit(RenderTypes.cutoutMovingBlock(), stack, collector);
        stack.popPose();
        // From the north side, where needles are modelled, to the dial below, its zero turned so that it stands upright on a lung that lies.
        stack.rotate(Axis.XN, Mth.HALF_PI);
        stack.rotate(Axis.ZP, Mth.PI);
        stack.translate(-0.5F, -0.5F, -0.5F);
        state.needle.submit(RenderTypes.cutoutMovingBlock(), stack, collector);
        stack.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private Direction facing = Direction.UP;
        private float width = 1;
        private SuperByteBufferRenderState bellows, needle;
    }
}
