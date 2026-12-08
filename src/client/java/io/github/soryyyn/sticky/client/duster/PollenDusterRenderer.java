package io.github.soryyyn.sticky.client.duster;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.duster.PollenDusterBlockEntity;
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

/** Like Create's encased fan: the half shaft at the back turns with the network, the propeller inside spins fast. */
public class PollenDusterRenderer implements BlockEntityRenderer<PollenDusterBlockEntity, PollenDusterRenderer.State> {
    public PollenDusterRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftHalf;
        SuperByteBufferRenderState propeller;
        Direction.Axis axis;
        float angle;
        float propellerAngle;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PollenDusterBlockEntity duster, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(duster, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = duster.getBlockState();
        Direction facing = duster.facing();
        Direction back = facing.getOpposite();
        int color = KineticBlockEntityRenderer.getTintColor(duster);
        int backLight = level != null ? LightCoordsUtil.getLightCoords(level, duster.getBlockPos().relative(back))
            : LightCoordsUtil.FULL_BRIGHT;
        int frontLight = level != null ? LightCoordsUtil.getLightCoords(level, duster.getBlockPos().relative(facing))
            : LightCoordsUtil.FULL_BRIGHT;
        state.shaftHalf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, back)
            .cardinalLighting(lighting).light(backLight).color(color).extractRenderState();
        state.propeller = CachedBuffers.partialFacing(AllPartialModels.ENCASED_FAN_INNER, blockState, back)
            .cardinalLighting(lighting).light(frontLight).color(color).extractRenderState();
        state.axis = facing.getAxis();
        float speed = duster.getSpeed();
        float time = AnimationTickHolder.getRenderTime(level);
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, state.axis, duster.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, speed) + offset) % 360;
        float propellerSpeed = speed * 5;
        if (propellerSpeed > 0)
            propellerSpeed = Mth.clamp(propellerSpeed, 80, 1280);
        else if (propellerSpeed < 0)
            propellerSpeed = Mth.clamp(propellerSpeed, -1280, -80);
        state.propellerAngle = KineticBlockEntityRenderer.getProgress(time, propellerSpeed) % 360;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(state.axis, Mth.DEG_TO_RAD * state.angle);
        state.shaftHalf.submit(poseStack, collector);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.rotateCentered(state.axis, Mth.DEG_TO_RAD * state.propellerAngle);
        state.propeller.submit(poseStack, collector);
        poseStack.popPose();
    }
}
