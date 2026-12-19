package io.github.soryyyn.elsewhere.client.unmaker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.SingleKineticRenderState;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationManager;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unmaker.UnmakerBlock;
import io.github.soryyyn.elsewhere.unmaker.UnmakerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What is in an Unmaker: its claws on the shaft, its Gloam, and the item that floats in it. Its parts come out of it as it
 * comes apart, circle round it, ever wider, and rise towards the opening.
 */
public class UnmakerRenderer implements BlockEntityRenderer<UnmakerBlockEntity, UnmakerRenderer.State> {
    /** Along the Y axis. */
    public static final PartialModel CLAWS = PartialModel.of(CreateElsewhere.asResource("block/unmaker/claws"));
    /** The Gloam in the base, as tools/unmaker_model.py leaves room for it. */
    private static final float GLOAM_FROM = 2 / 16f, GLOAM_HIGH = 2.5f / 16, GLOAM_IN = 2.01f / 16;
    private static final float ITEM_SIZE = 0.5f, PIECE_SIZE = 0.26f;

    private final ItemModelResolver items;

    public UnmakerRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    /** Loads the class, so the claws are known before the models load. */
    public static void init() {
    }

    public static class State extends SingleKineticRenderState {
        boolean hasClaws;
        float time, progress;
        @Nullable FluidRenderState gloam;
        @Nullable ItemStackRenderState item;
        final List<ItemStackRenderState> pieces = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(UnmakerBlockEntity unmaker, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(unmaker, state, crumbling);
        state.time = AnimationTickHolder.getRenderTime(level);
        state.progress = unmaker.progress(partialTick);
        state.hasClaws = !VisualizationManager.supportsVisualization(level);
        if (state.hasClaws) {
            BlockState block = unmaker.getBlockState();
            state.axis = block.getValue(UnmakerBlock.HORIZONTAL_AXIS);
            state.model = CachedBuffers.partialFacingVertical(CLAWS, block, state.axis.getPositive())
                .cardinalLighting(level).light(state.lightCoords).color(KineticBlockEntityRenderer.getTintColor(unmaker))
                .extractRenderState();
            state.angle = KineticBlockEntityRenderer.getDegrees(state.axis, unmaker, state, level);
        }
        float full = (float) unmaker.tank().millibuckets() / ElsewhereConfig.UNMAKER_TANK_MB;
        state.gloam = full <= 0 ? null : FluidRenderHelper.extractFluidRenderState(
            level instanceof BlockAndTintGetter getter ? getter : null, state.blockPos,
            Minecraft.getInstance().getModelManager().getFluidStateModelSet(), ElsewhereFluids.GLOAM, DataComponentPatch.EMPTY,
            GLOAM_IN, GLOAM_FROM, GLOAM_IN, 1 - GLOAM_IN, GLOAM_FROM + GLOAM_HIGH * full, 1 - GLOAM_IN, state.lightCoords, false,
            false);
        ItemStack in = unmaker.input().stack();
        state.item = in.isEmpty() ? null : drawn(in, level);
        state.pieces.clear();
        if (!in.isEmpty() && state.progress > 0)
            unmaker.pieces().forEach(piece -> state.pieces.add(drawn(piece, level)));
    }

    private ItemStackRenderState drawn(ItemStack stack, @Nullable Level level) {
        ItemStackRenderState drawn = new ItemStackRenderState();
        items.updateForTopItem(drawn, stack, ItemDisplayContext.FIXED, level, null, 0);
        return drawn;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.gloam != null)
            state.gloam.submit(poseStack, collector);
        if (state.item != null) {
            float shake = 0.02f * state.progress * Mth.sin(state.time * 2.3f);
            float bob = 0.02f * Mth.sin(state.time * 0.1f);
            item(state.item, ITEM_SIZE * (1 - 0.75f * state.progress * state.progress), 0.5f + shake, 0.55f + bob, 0.5f,
                state.time * 2, state, poseStack, collector);
            float out = Mth.clamp(state.progress * 1.2f, 0, 1), high = state.progress * state.progress;
            for (int i = 0; i < state.pieces.size(); i++) {
                float turn = state.time * 0.12f + state.progress * 5 + i * Mth.TWO_PI / state.pieces.size();
                float far = 0.28f * Mth.sin(out * Mth.PI * 0.75f) / Mth.sin(Mth.HALF_PI);
                item(state.pieces.get(i), PIECE_SIZE * out, 0.5f + Mth.cos(turn) * far,
                    0.5f + 0.42f * high + 0.04f * Mth.sin(turn * 2), 0.5f + Mth.sin(turn) * far, state.time * 5 + i * 70, state,
                    poseStack, collector);
            }
        }
        if (state.hasClaws)
            state.submit(poseStack, collector);
    }

    private static void item(ItemStackRenderState item, float size, float x, float y, float z, float degrees, State state,
        PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.rotateDegrees(Axis.YP, degrees % 360);
        poseStack.scale(size, size, size);
        item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
