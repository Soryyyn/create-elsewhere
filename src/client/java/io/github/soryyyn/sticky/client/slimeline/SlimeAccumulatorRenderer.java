package io.github.soryyyn.sticky.client.slimeline;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.slimeline.SlimeAccumulatorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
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
 * The slime inside a Slime Accumulator (drawn by its controller, across all of it) and the press plate on top of it:
 * the more it holds, the lower the plate and the flatter the slime.
 */
public class SlimeAccumulatorRenderer implements BlockEntityRenderer<SlimeAccumulatorBlockEntity, SlimeAccumulatorRenderer.State> {
    private static final float INSET = 1.5f / 16;
    private static final float FLOOR = 1 / 16f;
    private static final float CEILING = 1 / 16f;
    private static final float PLATE = 2 / 16f;
    /** Full, the slime is squashed to this much of its height. */
    private static final float SQUASHED = 0.35f;

    public SlimeAccumulatorRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        @Nullable FluidRenderState slime;
        @Nullable SuperByteBufferRenderState plate;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(SlimeAccumulatorBlockEntity accumulator, Vec3 camera) {
        return accumulator.isController() && BlockEntityRenderer.super.shouldRender(accumulator, camera);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public void extractRenderState(SlimeAccumulatorBlockEntity accumulator, State state, float partialTick,
        Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(accumulator, state, crumbling);
        int width = accumulator.getWidth();
        int height = accumulator.getHeight();
        float fill = Mth.clamp(accumulator.shownFill(partialTick), 0, 1);
        float room = height - FLOOR - CEILING - PLATE;
        float top = FLOOR + room * (1 - (1 - SQUASHED) * fill);
        // the slime heaves a little while it is charged or drawn from
        if (accumulator.lastInput() > 0 || accumulator.lastOutput() > 0) {
            float time = AnimationTickHolder.getRenderTime(level);
            top += Mth.sin(time * 0.35f) / 64f;
        }
        BlockAndTintGetter tint = level instanceof BlockAndTintGetter getter ? getter : null;
        state.slime = FluidRenderHelper.extractFluidRenderState(tint, state.blockPos,
            Minecraft.getInstance().getModelManager().getFluidStateModelSet(), StickyFluids.MYSTERIOUS_OOZE,
            DataComponentPatch.EMPTY, INSET, FLOOR, INSET, width - INSET, top, width - INSET, state.lightCoords, true,
            false);
        state.plate = CachedBuffers.block(AllBlocks.COPPER_CASING.defaultBlockState())
            .translate(INSET, top, INSET).scale(width - 2 * INSET, PLATE, width - 2 * INSET)
            .light(state.lightCoords).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.slime != null)
            state.slime.submit(poseStack, collector);
        if (state.plate != null)
            state.plate.submit(poseStack, collector);
    }
}
