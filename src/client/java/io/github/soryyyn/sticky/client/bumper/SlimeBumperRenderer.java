package io.github.soryyyn.sticky.client.bumper;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.bumper.SlimeBumperBlock;
import io.github.soryyyn.sticky.bumper.SlimeBumperBlockEntity;
import io.github.soryyyn.sticky.client.StickyPartialModels;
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
 * The Slime Bumper's pad, turned to face its way: it squishes flat against the casing and spreads out when something
 * bounces off it, then wobbles back.
 */
public class SlimeBumperRenderer implements BlockEntityRenderer<SlimeBumperBlockEntity, SlimeBumperRenderer.State> {
    /** Where the pad sits on the casing, in blocks from the back. */
    private static final float PAD_BASE = 10f / 16;
    /** How much thinner the pad gets at the flattest, and how much wider. */
    private static final float FLATTEN = 0.45f;
    private static final float SPREAD = 0.08f;

    public SlimeBumperRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState pad;
        Direction facing;
        float squish;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SlimeBumperBlockEntity bumper, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(bumper, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = bumper.getBlockState();
        state.facing = blockState.getValue(SlimeBumperBlock.FACING);
        int light = level != null ? LightCoordsUtil.getLightCoords(level, bumper.getBlockPos().relative(state.facing))
            : LightCoordsUtil.FULL_BRIGHT;
        state.pad = CachedBuffers.partial(StickyPartialModels.SLIME_BUMPER_PAD, blockState).cardinalLighting(lighting)
            .light(light).extractRenderState();
        state.squish = bumper.squish(partialTick);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        // the pad is modelled facing up
        switch (state.facing) {
            case DOWN -> poseStack.rotateCentered(Direction.Axis.X, Mth.PI);
            case NORTH -> poseStack.rotateCentered(Direction.Axis.X, -Mth.HALF_PI);
            case SOUTH -> poseStack.rotateCentered(Direction.Axis.X, Mth.HALF_PI);
            case EAST -> poseStack.rotateCentered(Direction.Axis.Z, -Mth.HALF_PI);
            case WEST -> poseStack.rotateCentered(Direction.Axis.Z, Mth.HALF_PI);
            default -> {
            }
        }
        if (state.squish > 0) {
            float spread = 1 + SPREAD * state.squish;
            poseStack.translate(0.5f, PAD_BASE, 0.5f);
            poseStack.scale(spread, 1 - FLATTEN * state.squish, spread);
            poseStack.translate(-0.5f, -PAD_BASE, -0.5f);
        }
        state.pad.submit(RenderTypes.translucentMovingBlock(), poseStack, collector);
        poseStack.popPose();
    }
}
