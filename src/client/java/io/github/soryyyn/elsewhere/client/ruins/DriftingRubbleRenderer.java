package io.github.soryyyn.elsewhere.client.ruins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.gullet.GloamRenderTypes;
import java.util.Random;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The pieces of Drifting Rubble: cubes of brick that turn and bob, each its own way, the biggest in the middle hardly
 * at all as it can be stood on. Cyan and red stick out on either side of them, as if the picture had slipped.
 */
public class DriftingRubbleRenderer implements BlockEntityRenderer<BlockEntity, DriftingRubbleRenderer.State> {
    private static final RenderType BRICKS =
        RenderTypes.entityCutoutCull(CreateElsewhere.asResource("textures/block/fallstone_bricks.png"));
    private static final int CYAN = 0xFF46E2F5, RED = 0xFFFF4A6A;
    /** How far the colours stick out, and how far behind the piece they are. */
    private static final float SPLIT = 0.022f, BEHIND = 0.06f;
    private static final int VIEW_DISTANCE = 112;
    /** Further away only the biggest piece is drawn, without its colours. */
    private static final int WHOLE_WITHIN = 40;

    public DriftingRubbleRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        float time;
        boolean whole;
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
    public void extractRenderState(BlockEntity rubble, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(rubble, state, partialTick, camera, crumbling);
        state.time = rubble.getLevel() == null ? 0 : rubble.getLevel().getGameTime() % 1_000_000 + partialTick;
        state.whole = Vec3.atCenterOf(rubble.getBlockPos()).closerThan(camera, WHOLE_WITHIN);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Random random = new Random(Mth.murmurHash3Mixer(state.blockPos.hashCode()));
        Vec3 away = Vec3.atCenterOf(state.blockPos).subtract(camera.pos).normalize();
        Vector3f aside = camera.orientation.transform(new Vector3f(SPLIT, 0, 0));
        int pieces = 4 + random.nextInt(4);
        for (int i = 0; i < (state.whole ? pieces : 1); i++) {
            boolean main = i == 0;
            float size = main ? 0.5f : 0.1f + random.nextFloat() * 0.2f;
            float out = main ? 0 : 0.35f + random.nextFloat() * 0.3f, round = random.nextFloat() * Mth.TWO_PI;
            float phase = random.nextFloat() * Mth.TWO_PI, speed = 0.6f + random.nextFloat() * 0.8f;
            float bob = (main ? 0.02f : 0.09f) * Mth.sin(state.time * 0.035f * speed + phase);
            float x = 0.5f + out * Mth.cos(round + state.time * 0.002f), z = 0.5f + out * Mth.sin(round + state.time * 0.002f);
            float y = main ? 0.47f : 0.15f + random.nextFloat() * 0.8f;
            float turn = random.nextFloat() * 360 + state.time * (main ? 0 : 0.7f * speed);
            float lean = main ? 0 : random.nextFloat() * 360 + state.time * 0.4f * speed;
            float u = random.nextInt(8) / 16f, v = random.nextInt(8) / 16f;

            poseStack.pushPose();
            poseStack.translate(x, y + bob, z);
            for (int side = -1; state.whole && side <= 1; side += 2) {
                int colour = side < 0 ? CYAN : RED;
                poseStack.pushPose();
                poseStack.translate(side * aside.x + away.x * BEHIND, side * aside.y + away.y * BEHIND,
                    side * aside.z + away.z * BEHIND);
                turn(poseStack, turn, lean);
                collector.submitCustomGeometry(poseStack, GloamRenderTypes.PLAIN, (pose, buffer) ->
                    cube(pose, buffer, size, colour, 0.5f, 0.5f, 0, LightCoordsUtil.FULL_BRIGHT));
                poseStack.popPose();
            }
            turn(poseStack, turn, lean);
            collector.submitCustomGeometry(poseStack, BRICKS, (pose, buffer) ->
                cube(pose, buffer, size, -1, u, v, size, state.lightCoords));
            poseStack.popPose();
        }
    }

    private static void turn(PoseStack poseStack, float turn, float lean) {
        poseStack.rotateDegrees(Axis.YP, turn);
        poseStack.rotateDegrees(Axis.XP, lean);
    }

    private static void cube(PoseStack.Pose pose, VertexConsumer buffer, float size, int colour, float u, float v,
        float textured, int light) {
        for (Direction side : Direction.values()) {
            Vector3f right = VoidglassRenderer.right(side).getUnitVec3f().mul(size / 2, new Vector3f());
            Vector3f up = VoidglassRenderer.up(side).getUnitVec3f().mul(size / 2, new Vector3f());
            Vector3f out = side.getUnitVec3f().mul(size / 2, new Vector3f());
            for (int corner = 0; corner < 4; corner++) {
                int r = corner == 1 || corner == 2 ? 1 : 0, t = corner / 2;
                Vector3f at = new Vector3f(out).fma(2 * r - 1, right).fma(2 * t - 1, up);
                buffer.addVertex(pose, at.x, at.y, at.z).setColor(colour).setUv(u + r * textured, v + (1 - t) * textured)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
            }
        }
    }
}
