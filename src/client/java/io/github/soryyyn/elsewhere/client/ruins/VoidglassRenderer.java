package io.github.soryyyn.elsewhere.client.ruins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The stars behind Voidglass, drawn just over its block model, and the split colours where the window ends. The model is
 * what is left of it far away.
 */
public class VoidglassRenderer implements BlockEntityRenderer<BlockEntity, VoidglassRenderer.State> {
    private static final int VIEW_DISTANCE = 160;

    public VoidglassRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        final boolean[] seen = new boolean[6];
        /** The colour of the corners, by direction. */
        final int[] ends = new int[6];
        float over;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void extractRenderState(BlockEntity glass, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(glass, state, partialTick, camera, crumbling);
        Level level = glass.getLevel();
        BlockPos pos = glass.getBlockPos();
        // further away the depth buffer is coarser
        state.over = 0.002f + 0.0004f * (float) camera.distanceTo(Vec3.atCenterOf(pos));
        for (Direction side : Direction.values()) {
            state.seen[side.ordinal()] = level == null || isSeen(level, pos, side);
            if (state.seen[side.ordinal()])
                state.ends[side.ordinal()] = ends(level, pos, side);
        }
    }

    private static boolean isSeen(Level level, BlockPos pos, Direction side) {
        BlockState next = level.getBlockState(pos.relative(side));
        return !next.is(RuinsBlocks.VOIDGLASS) && !next.isSolidRender();
    }

    private static int ends(@Nullable Level level, BlockPos pos, Direction side) {
        Direction right = right(side), up = up(side);
        return ARGB.color(end(level, pos, side, up), end(level, pos, side, right.getOpposite()),
            end(level, pos, side, right), end(level, pos, side, up.getOpposite()));
    }

    private static int end(@Nullable Level level, BlockPos pos, Direction side, Direction towards) {
        if (level == null)
            return 255;
        BlockPos next = pos.relative(towards);
        return level.getBlockState(next).is(RuinsBlocks.VOIDGLASS) && isSeen(level, next, side) ? 0 : 255;
    }

    static Direction up(Direction side) {
        return side.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
    }

    /** To the right on a side, looked at from outside. */
    static Direction right(Direction side) {
        return side == Direction.UP ? Direction.EAST : side == Direction.DOWN ? Direction.WEST : side.getCounterClockWise();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        collector.submitCustomGeometry(poseStack, RuinsRenderTypes.VOIDGLASS, (pose, buffer) -> {
            for (Direction side : Direction.values())
                if (state.seen[side.ordinal()])
                    side(pose, buffer, side, state.over, state.ends[side.ordinal()], 0, 0, 1, 1, LightCoordsUtil.FULL_BRIGHT);
        });
    }

    /** A whole side of a block, {@code over} it, with a part of a texture. */
    static void side(PoseStack.Pose pose, VertexConsumer buffer, Direction side, float over, int colour, float u0,
        float v0, float u1, float v1, int light) {
        Vector3f right = right(side).getUnitVec3f().mul(0.5f, new Vector3f());
        Vector3f up = up(side).getUnitVec3f().mul(0.5f, new Vector3f());
        Vector3f out = side.getUnitVec3f().mul(0.5f + over, new Vector3f()).add(0.5f, 0.5f, 0.5f);
        corner(pose, buffer, side, new Vector3f(out).sub(right).sub(up), colour, u0, v0, light);
        corner(pose, buffer, side, new Vector3f(out).add(right).sub(up), colour, u1, v0, light);
        corner(pose, buffer, side, new Vector3f(out).add(right).add(up), colour, u1, v1, light);
        corner(pose, buffer, side, new Vector3f(out).sub(right).add(up), colour, u0, v1, light);
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, Direction side, Vector3f at, int colour,
        float u, float v, int light) {
        buffer.addVertex(pose, at.x, at.y, at.z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
}
