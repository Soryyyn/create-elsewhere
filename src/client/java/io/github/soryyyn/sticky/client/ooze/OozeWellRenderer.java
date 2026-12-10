package io.github.soryyyn.sticky.client.ooze;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.client.StickyPartialModels;
import io.github.soryyyn.sticky.ooze.OozeTank;
import io.github.soryyyn.sticky.ooze.OozeWellBlock;
import io.github.soryyyn.sticky.ooze.OozeWellBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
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
 * The Ooze Well: the shaft turning through it, and the pump chamber on top (its copper posts, glass and lid, with what
 * it pumped inside at the tank's level) stroking up and down over the plunger once a turn, at the top a fifth of a
 * block over the well.
 */
public class OozeWellRenderer implements BlockEntityRenderer<OozeWellBlockEntity, OozeWellRenderer.State> {
    /** How high the chamber strokes: a fifth of a block. */
    private static final float STROKE = 3.2f / 16;
    /** The inside of the chamber, in blocks: inside the glass, from the gearbox's top up to under the lid. */
    private static final float INSIDE = 2.1f / 16;
    private static final float FLOOR = 10.5f / 16;
    private static final float FULL = 13.5f / 16;
    /** How much of the ooze's colour covers what is behind it, out of 255. */
    private static final int OOZE_ALPHA = 0xD0;

    public OozeWellRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftNegative;
        SuperByteBufferRenderState shaftPositive;
        SuperByteBufferRenderState chamber;
        FluidRenderHelper.@Nullable FluidRenderState ooze;
        Direction.Axis axis;
        float angle;
        float lift;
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
        state.axis = blockState.getValue(OozeWellBlock.HORIZONTAL_AXIS);
        int light = level != null ? LightCoordsUtil.getLightCoords(level, well.getBlockPos().above())
            : LightCoordsUtil.FULL_BRIGHT;
        int tint = KineticBlockEntityRenderer.getTintColor(well);
        Direction negative = Direction.fromAxisAndDirection(state.axis, Direction.AxisDirection.NEGATIVE);
        state.shaftNegative = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, negative)
            .cardinalLighting(lighting).light(light(level, well, negative)).color(tint).extractRenderState();
        state.shaftPositive = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, negative.getOpposite())
            .cardinalLighting(lighting).light(light(level, well, negative.getOpposite())).color(tint).extractRenderState();
        state.chamber = CachedBuffers.partial(StickyPartialModels.OOZE_WELL_CHAMBER, blockState).cardinalLighting(lighting)
            .light(light).extractRenderState();
        float time = AnimationTickHolder.getRenderTime(level);
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, state.axis, well.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, well.getSpeed()) + offset) % 360;
        // down at the start of a turn, up half way round
        state.lift = STROKE * (1 - Mth.cos(Mth.DEG_TO_RAD * state.angle)) / 2;
        state.ooze = ooze(well, level, light, state.lift);
    }

    private static int light(@Nullable Level level, OozeWellBlockEntity well, Direction side) {
        return level != null ? LightCoordsUtil.getLightCoords(level, well.getBlockPos().relative(side))
            : LightCoordsUtil.FULL_BRIGHT;
    }

    /** What it pumped, in the chamber up to the tank's level, lifted with the chamber. */
    private static FluidRenderHelper.@Nullable FluidRenderState ooze(OozeWellBlockEntity well, @Nullable Level level,
        int light, float lift) {
        if (!(level instanceof ClientLevel client))
            return null;
        FluidStack stack = well.tank.getFluid();
        if (stack.isEmpty())
            return null;
        float top = FLOOR + (FULL - FLOOR) * Math.min(1, stack.getAmount() / (float) OozeTank.CAPACITY);
        if (top <= FLOOR + 0.01f)
            return null;
        FluidRenderHelper.FluidRenderState fluid = FluidRenderHelper.extractFluidRenderState(client,
            well.getBlockPos(), Minecraft.getInstance().getModelManager().getFluidStateModelSet(), stack.getFluid(),
            stack.getComponentChanges(), INSIDE, FLOOR + lift, INSIDE, 1 - INSIDE, top + lift, 1 - INSIDE, light, false,
            false);
        return new FluidRenderHelper.FluidRenderState(RenderTypes.translucentMovingBlock(), fluid.fluidTexture(),
            fluid.tint() & 0xFFFFFF | OOZE_ALPHA << 24, fluid.lightEmission(), fluid.xMin(), fluid.yMin(), fluid.zMin(),
            fluid.xMax(), fluid.yMax(), fluid.zMax(), fluid.lightCoords(), false, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(state.axis, Mth.DEG_TO_RAD * state.angle);
        state.shaftNegative.submit(poseStack, collector);
        state.shaftPositive.submit(poseStack, collector);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0, state.lift, 0);
        state.chamber.submit(poseStack, collector);
        poseStack.popPose();
        if (state.ooze != null)
            state.ooze.submit(poseStack, collector);
    }
}
