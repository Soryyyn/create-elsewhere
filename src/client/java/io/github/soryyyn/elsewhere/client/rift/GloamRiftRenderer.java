package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What moves on a Gloam Rift: the packages over the pool and the rings they make ({@link RiftEffects}). Also the items
 * in its frequency slots, as on a Redstone Link. The rim and the pool are block models.
 */
public class GloamRiftRenderer extends SmartBlockEntityRenderer<GloamRiftBlockEntity, GloamRiftRenderer.State> {
    private static final PartialModel RIPPLE = PartialModel.of(CreateElsewhere.asResource("block/gloam_rift/ripple")),
        RIPPLE_BELOW = PartialModel.of(CreateElsewhere.asResource("block/gloam_rift/ripple_below"));

    /** Loads the partial model and the shaders: called once, before models load. */
    public static void init() {
        RiftRenderTypes.init();
    }

    public GloamRiftRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends SmartRenderState {
        final List<SuperByteBufferRenderState> parts = new ArrayList<>();
        final List<RiftPackage> packages = new ArrayList<>();
        final List<RiftPassing> passing = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GloamRiftBlockEntity rift, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        super.extractRenderState(rift, state, partialTick, camera, crumbling);
        state.parts.clear();
        state.packages.clear();
        state.passing.clear();
        RiftEffects effects = rift.getBehaviour(RiftEffects.TYPE);
        if (effects == null || rift.getLevel() == null)
            return;
        BlockPos center = rift.center();
        Vec3 middle = Vec3.atLowerCornerOf(center.subtract(rift.getBlockPos())).add(0.5, 0, 0.5);
        int light = LightCoordsUtil.getLightCoords(rift.getLevel(), center.above());
        for (RiftEffects.Ring ring : effects.rings(partialTick))
            state.parts.add(ripple(rift, middle, ring));
        state.packages.addAll(effects.dropping(partialTick, middle, light));
        state.passing.addAll(effects.sinking(partialTick, middle, light));
    }

    /** A ring round the spot it belongs to, as dark as the pool where it ends. */
    private static SuperByteBufferRenderState ripple(GloamRiftBlockEntity rift, Vec3 middle, RiftEffects.Ring ring) {
        float size = ring.size();
        return CachedBuffers.partial(ring.below() ? RIPPLE_BELOW : RIPPLE, rift.getBlockState())
            .translate((float) (middle.x + ring.from().x / 16 * (1 - size)), ring.below() ? -ring.lift() : ring.lift(),
                (float) (middle.z + ring.from().z / 16 * (1 - size)))
            .scale(size, 1, size).translate(-0.5f, 0, -0.5f)
            .color(ring.colour()).disableDiffuse().light(LightCoordsUtil.FULL_BRIGHT).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        state.parts.forEach(part -> part.submit(poseStack, collector));
        state.packages.forEach(box -> box.submit(poseStack, collector));
        state.passing.forEach(passing -> passing.submit(poseStack, collector));
    }
}
