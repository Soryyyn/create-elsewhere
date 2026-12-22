package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The gauges of a receiver tank bigger than one block, drawn by its controller: one on each side, in the middle of its
 * lowest blocks and as big as a lone receiver's, like the gauges of Create's boiler. A lone receiver has its gauges in
 * its block model.
 */
public class VacuumReceiverRenderer implements BlockEntityRenderer<VacuumReceiverBlockEntity, VacuumReceiverRenderer.State> {
    public static final PartialModel DIAL = PartialModel.of(CreateElsewhere.asResource("block/vacuum_receiver/dial"));
    public static final PartialModel NEEDLE = PartialModel.of(CreateElsewhere.asResource("block/vacuum_receiver/needle"));
    /** Where the needle points at 0 atm and how far it turns an atm, clockwise from up, as tools/pressure_look.py draws it in the block models. */
    private static final float ZERO = -120, STEP = 24;

    public VacuumReceiverRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** Loads the class, so the dial and needle are known before the models load. */
    static void init() {
    }

    public static class State extends BlockEntityRenderState {
        private final List<SuperByteBufferRenderState> gauges = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VacuumReceiverBlockEntity receiver, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(receiver, state, crumbling);
        state.gauges.clear();
        BlockState block = receiver.getBlockState();
        if (!receiver.isController() || receiver.blocks() <= 1 || !block.hasProperty(VacuumReceiverBlock.ATM))
            return;
        int width = receiver.getWidth();
        float middle = width / 2F;
        float needle = Mth.DEG_TO_RAD * (ZERO + STEP * block.getValue(VacuumReceiverBlock.ATM));
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        int across = (width - 1) / 2;
        BlockPos[] fronts = {state.blockPos.offset(across, 0, -1), state.blockPos.offset(-1, 0, across),
            state.blockPos.offset(across, 0, width), state.blockPos.offset(width, 0, across)};
        for (int quarter = 0; quarter < 4; quarter++) {
            int light = SmartBlockEntityRenderer.getLightCoords(level, fronts[quarter]);
            for (PartialModel part : List.of(DIAL, NEEDLE)) {
                SuperByteBuffer gauge = CachedBuffers.partial(part, block)
                    .translate(middle, 0, middle).rotateY(Mth.HALF_PI * quarter).translate(-0.5F, 0, -middle);
                if (part == NEEDLE)
                    gauge.translate(0.5F, 0.5F, 0).rotateZ(needle).translate(-0.5F, -0.5F, 0);
                state.gauges.add(gauge.cardinalLighting(lighting).light(light).extractRenderState());
            }
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState gauge : state.gauges)
            gauge.submit(RenderTypes.cutoutMovingBlock(), poseStack, collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
