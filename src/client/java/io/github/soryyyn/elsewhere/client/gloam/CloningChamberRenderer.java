package io.github.soryyyn.elsewhere.client.gloam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.CloningChamberBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Cloning Chamber's Gloam, which falls upward: it hangs from the top and grows down to its level, with a stream
 * rising from the floor while it is piped in and a heaving surface while a copy comes out.
 */
public class CloningChamberRenderer implements BlockEntityRenderer<CloningChamberBlockEntity, CloningChamberRenderer.State> {
    private static final float INSET = 2 / 16f;
    private static final float STREAM = 1 / 16f;
    private static final float FLOOR = 1 / 16f;

    public CloningChamberRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        public @Nullable FluidRenderState gloam;
        @Nullable FluidRenderState stream;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CloningChamberBlockEntity chamber, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(chamber, state, crumbling);
        float time = AnimationTickHolder.getRenderTime(level);

        state.gloam = null;
        state.stream = null;
        float fill = chamber.gloamLevel(partialTick);
        BlockAndTintGetter tint = level instanceof BlockAndTintGetter getter ? getter : null;
        float top = CloningChamberBlockEntity.GLOAM_TOP;
        float surface = top - fill * CloningChamberBlockEntity.GLOAM_DEPTH;
        if (fill > 0.002f) {
            if (chamber.status() == CloningChamberBlockEntity.Status.BUBBLING)
                surface += (Mth.sin(time * 1.7f) * 0.6f + Mth.sin(time * 3.1f) * 0.4f) / 18f;
            surface = Math.max(surface, INSET / 2);
            state.gloam = gloam(tint, state, INSET, surface, INSET, 1 - INSET, top, 1 - INSET, true);
        }
        if (chamber.pouring()) {
            float sway = Mth.sin(time * 0.9f) / 128f;
            float min = 0.5f - STREAM + sway;
            float max = 0.5f + STREAM + sway;
            state.stream = gloam(tint, state, min, FLOOR, min, max, Math.min(top, surface + 0.02f), max, false);
        }
    }

    private FluidRenderState gloam(@Nullable BlockAndTintGetter level, State state, float xMin, float yMin, float zMin,
        float xMax, float yMax, float zMax, boolean bottom) {
        FluidStateModelSet models = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
        return FluidRenderHelper.extractFluidRenderState(level, state.blockPos, models,
            ElsewhereFluids.GLOAM, DataComponentPatch.EMPTY, xMin, yMin, zMin, xMax, yMax, zMax,
            state.lightCoords, bottom, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.gloam != null)
            state.gloam.submit(poseStack, collector);
        if (state.stream != null)
            state.stream.submit(poseStack, collector);
    }
}
