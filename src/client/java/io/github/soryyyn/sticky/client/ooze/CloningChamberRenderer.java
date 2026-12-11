package io.github.soryyyn.sticky.client.ooze;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.ooze.CloningChamberBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Cloning Chamber's growing copy, turning slowly inside, and the half shaft coming up from below. */
public class CloningChamberRenderer implements BlockEntityRenderer<CloningChamberBlockEntity, CloningChamberRenderer.State> {
    private final EntityRenderDispatcher entities;

    public CloningChamberRenderer(BlockEntityRendererProvider.Context context) {
        entities = context.entityRenderer();
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftHalf;
        float shaftAngle;
        @Nullable EntityRenderState copy;
        float scale;
        float spin;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CloningChamberBlockEntity chamber, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(chamber, state, crumbling);
        BlockState blockState = chamber.getBlockState();
        state.shaftHalf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, Direction.DOWN)
            .light(state.lightCoords).color(KineticBlockEntityRenderer.getTintColor(chamber)).extractRenderState();
        float time = AnimationTickHolder.getRenderTime(level);
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, Direction.Axis.Y, chamber.getBlockPos());
        state.shaftAngle = (KineticBlockEntityRenderer.getProgress(time, chamber.getSpeed()) + offset) % 360;
        state.copy = null;
        Entity display = chamber.display();
        if (display == null)
            return;
        state.copy = entities.extractEntity(display, partialTick);
        state.copy.lightCoords = state.lightCoords;
        if (state.copy instanceof OozeRenderState ooze)
            ooze.create_sticky$setOoze(true);
        float fit = Math.min(1, 0.8f / Math.max(display.getBbWidth(), display.getBbHeight()));
        state.scale = fit * (0.15f + 0.85f * chamber.progress());
        state.spin = time * 1.5f % 360;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(Direction.Axis.Y, Mth.DEG_TO_RAD * state.shaftAngle);
        state.shaftHalf.submit(poseStack, collector);
        poseStack.popPose();
        if (state.copy == null)
            return;
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.1f, 0.5f);
        poseStack.rotateDegrees(Axis.YP, state.spin);
        poseStack.scale(state.scale, state.scale, state.scale);
        entities.submit(state.copy, camera, 0, 0, 0, poseStack, collector);
        poseStack.popPose();
    }
}
