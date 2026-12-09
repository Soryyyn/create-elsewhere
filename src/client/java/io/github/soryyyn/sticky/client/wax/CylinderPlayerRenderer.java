package io.github.soryyyn.sticky.client.wax;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.wax.CylinderPlayerBlock;
import io.github.soryyyn.sticky.wax.CylinderPlayerBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The half shaft at the Cylinder Player's back, turning with the network. */
public class CylinderPlayerRenderer implements BlockEntityRenderer<CylinderPlayerBlockEntity, CylinderPlayerRenderer.State> {
    public CylinderPlayerRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftHalf;
        Direction.Axis axis;
        float angle;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CylinderPlayerBlockEntity player, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(player, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = player.getBlockState();
        Direction back = blockState.getValue(CylinderPlayerBlock.HORIZONTAL_FACING).getOpposite();
        int light = level != null ? LightCoordsUtil.getLightCoords(level, player.getBlockPos().relative(back))
            : LightCoordsUtil.FULL_BRIGHT;
        state.shaftHalf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, back)
            .cardinalLighting(lighting).light(light).color(KineticBlockEntityRenderer.getTintColor(player))
            .extractRenderState();
        state.axis = back.getAxis();
        float time = AnimationTickHolder.getRenderTime(level);
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, state.axis, player.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, player.getSpeed()) + offset) % 360;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(state.axis, Mth.DEG_TO_RAD * state.angle);
        state.shaftHalf.submit(poseStack, collector);
        poseStack.popPose();
    }
}
