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
import io.github.soryyyn.sticky.client.StickyPartialModels;
import io.github.soryyyn.sticky.ooze.OozeWellBlock;
import io.github.soryyyn.sticky.ooze.OozeWellBlockEntity;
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

/**
 * The Ooze Well: the half shaft at its back turning with the network, and its beam rocking up and down once a turn, as
 * a pumpjack's walking beam does, over all 3 blocks of the well.
 */
public class OozeWellRenderer implements BlockEntityRenderer<OozeWellBlockEntity, OozeWellRenderer.State> {
    /** The beam reaches 2 blocks past the crank box this renders from. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /** How far the beam tips either way, in degrees. */
    private static final float TILT = 12;
    /** Where the beam is held, on top of its post: in the post's top block, the model facing north. */
    private static final float PIVOT_Y = 11.5f / 16;

    public OozeWellRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftHalf;
        SuperByteBufferRenderState beam;
        Direction.Axis axis;
        Direction front;
        float angle;
        float facing;
        float tilt;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(OozeWellBlockEntity well, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(well, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = well.getBlockState();
        Direction front = blockState.getValue(OozeWellBlock.HORIZONTAL_FACING);
        Direction back = front.getOpposite();
        int shaftLight = level != null ? LightCoordsUtil.getLightCoords(level, well.getBlockPos().relative(back))
            : LightCoordsUtil.FULL_BRIGHT;
        int light = level != null ? LightCoordsUtil.getLightCoords(level, well.getBlockPos().relative(front).above())
            : LightCoordsUtil.FULL_BRIGHT;
        state.shaftHalf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, back)
            .cardinalLighting(lighting).light(shaftLight).color(KineticBlockEntityRenderer.getTintColor(well))
            .extractRenderState();
        state.beam = CachedBuffers.partial(StickyPartialModels.OOZE_WELL_BEAM, blockState).cardinalLighting(lighting)
            .light(light).extractRenderState();
        state.axis = back.getAxis();
        float time = AnimationTickHolder.getRenderTime(level);
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, state.axis, well.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, well.getSpeed()) + offset) % 360;
        state.front = front;
        state.facing = front.toYRot();
        state.tilt = TILT * Mth.sin(Mth.DEG_TO_RAD * state.angle);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(state.axis, Mth.DEG_TO_RAD * state.angle);
        state.shaftHalf.submit(poseStack, collector);
        poseStack.popPose();

        // the beam model faces north, in the block on top of the post; turned like the block models, then tipped
        // about its pivot
        poseStack.pushPose();
        poseStack.translate(state.front.getStepX() + 0.5, 1, state.front.getStepZ() + 0.5);
        poseStack.rotateDegrees(Axis.YP, 180 - state.facing);
        poseStack.translate(0, PIVOT_Y, 0);
        poseStack.rotateDegrees(Axis.XP, state.tilt);
        poseStack.translate(-0.5, -PIVOT_Y, -0.5);
        state.beam.submit(poseStack, collector);
        poseStack.popPose();
    }
}
