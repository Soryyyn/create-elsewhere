package io.github.soryyyn.elsewhere.client.unstablematter;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity;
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
 * The Cloning Chamber's Unstable Matter, which falls upward: it hangs from the top and grows down to its level, with a heaving
 * surface while a copy comes out.
 */
public class CloningChamberRenderer implements BlockEntityRenderer<CloningChamberBlockEntity, CloningChamberRenderer.State> {
    private static final float INSET = 1.25f / 16f;
    private static final float FULL = CloningChamberBlockEntity.UNSTABLE_MATTER_TOP - CloningChamberBlockEntity.UNSTABLE_MATTER_DEPTH;

    public CloningChamberRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        public @Nullable FluidRenderState unstableMatter;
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

        state.unstableMatter = null;
        float fill = chamber.unstableMatterLevel(partialTick);
        BlockAndTintGetter tint = level instanceof BlockAndTintGetter getter ? getter : null;
        float top = CloningChamberBlockEntity.UNSTABLE_MATTER_TOP;
        float surface = top - fill * CloningChamberBlockEntity.UNSTABLE_MATTER_DEPTH;
        if (fill > 0.002f) {
            if (chamber.status() == CloningChamberBlockEntity.Status.BUBBLING)
                surface += (Mth.sin(time * 1.7f) * 0.6f + Mth.sin(time * 3.1f) * 0.4f) / 18f;
            surface = Math.max(surface, FULL);
            state.unstableMatter = FluidRenderHelper.extractFluidRenderState(tint, state.blockPos,
                Minecraft.getInstance().getModelManager().getFluidStateModelSet(), ElsewhereFluids.UNSTABLE_MATTER,
                DataComponentPatch.EMPTY, INSET, surface, INSET, 1 - INSET, top, 1 - INSET, state.lightCoords, true, false);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.unstableMatter != null)
            state.unstableMatter.submit(poseStack, collector);
    }
}
