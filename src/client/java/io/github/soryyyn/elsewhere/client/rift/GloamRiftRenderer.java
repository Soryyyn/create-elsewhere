package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What moves on a Gloam Rift: the packages over the pool and the ripple they leave ({@link RiftEffects}). Also the items
 * in its frequency slots, as on a Redstone Link. The rim and the pool are block models.
 */
public class GloamRiftRenderer extends SmartBlockEntityRenderer<GloamRiftBlockEntity, GloamRiftRenderer.State> {
    private static final PartialModel RIPPLE = PartialModel.of(CreateElsewhere.asResource("block/gloam_rift/ripple"));
    private static final int RIPPLE_START = 0xFF48548A, RIPPLE_END = 0xFF151026;
    /** Of a hovering package, next to one lying in the world. */
    static final float PACKAGE_SIZE = 0.72f;
    /** Turns the brown of cardboard into the pool's colour. */
    private static final int GLOAM_TINT = 0xFF1B1958;

    /** Loads the partial model: called once, before models load. */
    public static void init() {
    }

    public GloamRiftRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends SmartRenderState {
        final List<SuperByteBufferRenderState> parts = new ArrayList<>();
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
        RiftEffects effects = rift.getBehaviour(RiftEffects.TYPE);
        if (effects == null || rift.getLevel() == null)
            return;
        BlockPos center = rift.center();
        Vec3 middle = Vec3.atLowerCornerOf(center.subtract(rift.getBlockPos())).add(0.5, 0, 0.5);
        int light = LightCoordsUtil.getLightCoords(rift.getLevel(), center.above());
        float ripple = effects.ripple(partialTick);
        if (ripple >= 0)
            state.parts.add(ripple(rift, middle, effects.rippleFrom(), ripple));
        for (RiftEffects.Pose pose : effects.poses(partialTick)) {
            PartialModel box = AllPartialModels.PACKAGES.get(BuiltInRegistries.ITEM.getKey(pose.stack().getItem()));
            if (box != null)
                state.parts.add(box(rift, box, middle, pose, light));
        }
    }

    /** The pool isn't shaded, so a package as dark as the pool is lit as brightly. */
    private static SuperByteBufferRenderState box(GloamRiftBlockEntity rift, PartialModel box, Vec3 middle,
        RiftEffects.Pose pose, int light) {
        float size = PACKAGE_SIZE * pose.size();
        return CachedBuffers.partial(box, rift.getBlockState())
            .translate((float) (middle.x + pose.pos().x / 16), (float) pose.pos().y / 16,
                (float) (middle.z + pose.pos().z / 16))
            .rotateY(pose.turn() * Mth.DEG_TO_RAD).rotateX(pose.lean() * Mth.DEG_TO_RAD)
            .scale(size, size * pose.stretch(), size)
            .translate(-0.5f, -PackageItem.getHeight(pose.stack()) / 2, -0.5f)
            .color(ARGB.srgbLerp(pose.gloam(), -1, GLOAM_TINT))
            .light(LightCoordsUtil.pack(Mth.lerpInt(pose.gloam(), LightCoordsUtil.block(light), 15),
                Mth.lerpInt(pose.gloam(), LightCoordsUtil.sky(light), 15)))
            .extractRenderState();
    }

    /** A ring growing from where something went in to the rim, fading into the pool's colour. */
    private static SuperByteBufferRenderState ripple(GloamRiftBlockEntity rift, Vec3 middle, Vec3 from, float run) {
        float size = Mth.lerp(1 - (1 - run) * (1 - run), 0.2f, 1);
        int colour = ARGB.srgbLerp(run, RIPPLE_START, RIPPLE_END);
        return CachedBuffers.partial(RIPPLE, rift.getBlockState())
            .translate((float) (middle.x + from.x / 16 * (1 - size)), 0, (float) (middle.z + from.z / 16 * (1 - size)))
            .scale(size, 1, size).translate(-0.5f, 0, -0.5f)
            .color(colour).disableDiffuse().light(LightCoordsUtil.FULL_BRIGHT).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        state.parts.forEach(part -> part.submit(poseStack, collector));
    }
}
