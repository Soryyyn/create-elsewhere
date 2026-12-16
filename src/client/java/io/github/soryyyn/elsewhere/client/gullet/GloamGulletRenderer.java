package io.github.soryyyn.elsewhere.client.gullet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.redstone.link.LinkRenderer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What moves on a Gloam Gullet: the packages over the pool and the rings they make ({@link GulletEffects}). Also the two
 * items it is linked by, drawn as on a Redstone Link, but without its slots to click on. The rim and the pool are block models.
 */
public class GloamGulletRenderer extends SmartBlockEntityRenderer<GloamGulletBlockEntity, GloamGulletRenderer.State> {
    private static final PartialModel RIPPLE = PartialModel.of(CreateElsewhere.asResource("block/gloam_gullet/ripple")),
        RIPPLE_BELOW = PartialModel.of(CreateElsewhere.asResource("block/gloam_gullet/ripple_below"));

    private static final GloamGulletSlot FIRST = new GloamGulletSlot(true), SECOND = new GloamGulletSlot(false);
    private final ItemModelResolver items;

    /** Loads the partial model and the shaders: called once, before models load. */
    public static void init() {
        GloamRenderTypes.init();
    }

    public GloamGulletRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        items = context.itemModelResolver();
    }

    public static class State extends SmartRenderState {
        final List<SuperByteBufferRenderState> parts = new ArrayList<>();
        final List<SoakedPackage> packages = new ArrayList<>();
        final List<GloamPassing> passing = new ArrayList<>();
        LinkRenderer.@Nullable LinkRenderState items;
        BlockState block;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GloamGulletBlockEntity gullet, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        super.extractRenderState(gullet, state, partialTick, camera, crumbling);
        state.parts.clear();
        state.packages.clear();
        state.passing.clear();
        state.block = gullet.getBlockState();
        state.items = LinkRenderer.LinkRenderState.create(FIRST, SECOND, items, gullet.channel().first().getStack(),
            gullet.channel().last().getStack(), gullet.getLevel());
        GulletEffects effects = gullet.getBehaviour(GulletEffects.TYPE);
        if (effects == null || gullet.getLevel() == null)
            return;
        BlockPos center = gullet.center();
        Vec3 middle = Vec3.atLowerCornerOf(center.subtract(gullet.getBlockPos())).add(0.5, 0, 0.5);
        int light = LightCoordsUtil.getLightCoords(gullet.getLevel(), center.above());
        for (GulletEffects.Ring ring : effects.rings(partialTick))
            state.parts.add(ripple(gullet, middle, ring));
        state.packages.addAll(effects.dropping(partialTick, middle, light));
        state.passing.addAll(effects.sinking(partialTick, middle, light));
    }

    /** A ring round the spot it belongs to, as dark as the pool where it ends. */
    private static SuperByteBufferRenderState ripple(GloamGulletBlockEntity gullet, Vec3 middle, GulletEffects.Ring ring) {
        float size = ring.size();
        return CachedBuffers.partial(ring.below() ? RIPPLE_BELOW : RIPPLE, gullet.getBlockState())
            .translate((float) (middle.x + ring.from().x / 16 * (1 - size)), ring.below() ? -ring.lift() : ring.lift(),
                (float) (middle.z + ring.from().z / 16 * (1 - size)))
            .scale(size, 1, size).translate(-0.5f, 0, -0.5f)
            .color(ring.colour()).disableDiffuse().light(LightCoordsUtil.FULL_BRIGHT).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.items != null)
            state.items.render(state.block, collector, poseStack, state.lightCoords);
        state.parts.forEach(part -> part.submit(poseStack, collector));
        state.packages.forEach(box -> box.submit(poseStack, collector));
        state.passing.forEach(passing -> passing.submit(poseStack, collector));
    }
}
