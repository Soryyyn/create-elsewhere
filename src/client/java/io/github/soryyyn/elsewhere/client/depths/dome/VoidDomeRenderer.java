package io.github.soryyyn.elsewhere.client.depths.dome;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.depths.dome.VoidDomeBlock;
import io.github.soryyyn.elsewhere.depths.dome.VoidDomeBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Draws the shaft behind a Void Dome and the gyroscope on it. Its two rings and its star lie low in the casing until the bubble opens.
 * Then they rise, and each ring leans over its own way.
 */
public class VoidDomeRenderer implements BlockEntityRenderer<VoidDomeBlockEntity, VoidDomeRenderer.State> {
    /** Where the gyroscope lies while the dome stands still, in pixels over the middle of the block, in each look tools/void_dome.py draws. */
    private enum Pose {
        A(1, 1.5f, 1.5f, false), B(0, 0.5f, 1.5f, true), C(0, 0.5f, 1.5f, false);

        private final float outer, inner, star;
        private final boolean yoke;

        Pose(float outer, float inner, float star, boolean yoke) {
            this.outer = outer / 16;
            this.inner = inner / 16;
            this.star = star / 16;
            this.yoke = yoke;
        }
    }

    /** The look drawn last: tools/void_dome.py --look sets it. */
    private static final Pose POSE = Pose.A;
    private static final PartialModel STAR = model("star"), OUTER = model("outer"), INNER = model("inner");
    /** The arms that carry the outer ring, in the look that has them. */
    private static final @Nullable PartialModel YOKE = POSE.yoke ? model("yoke") : null;
    /** How far over the middle of the block the gyroscope turns once the bubble is open. */
    private static final float RISEN = 5f / 16;
    private static final int LIGHT = 0x8BDCF7;

    public static class State extends BlockEntityRenderState {
        private final List<SuperByteBufferRenderState> parts = new ArrayList<>();
        private final Vector3f middle = new Vector3f();
        private float glow;
        private int colour;
    }

    /** Loads the class, so the parts are known before the models load. */
    public static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/void_dome/" + name));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VoidDomeBlockEntity dome, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        float time = AnimationTickHolder.getRenderTime(SmartBlockEntityRenderer.extractBase(dome, state, crumbling));
        float turned = time * dome.getSpeed() * 0.3f % 360 * Mth.DEG_TO_RAD, wave = Mth.sin(time * Mth.TWO_PI / 50);
        float open = Mth.smoothstep(dome.open(partialTick));
        float ring = Mth.lerp(open, POSE.outer, RISEN), core = Mth.lerp(open, POSE.inner, RISEN), high = Mth.lerp(open, POSE.star, RISEN);
        float size = Mth.lerp(open, 0.7f, 1) + open * wave * 0.06f;
        BlockState block = dome.getBlockState();
        Direction facing = block.getValue(VoidDomeBlock.FACING);

        state.parts.clear();
        state.parts.add(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, block, facing.getOpposite()).light(state.lightCoords)
            .rotateCentered(turned, facing.getAxis()).extractRenderState());
        if (YOKE != null)
            state.parts.add(part(YOKE, block, state.lightCoords).translate(0, ring, 0).rotateCentered(turned * 0.5f, Axis.Y).extractRenderState());
        state.parts.add(part(OUTER, block, state.lightCoords).translate(0, ring, 0).rotateCentered(turned * 0.5f, Axis.Y)
            .rotateCentered(open * 0.42f, Axis.X).extractRenderState());
        state.parts.add(part(INNER, block, LightCoordsUtil.FULL_BRIGHT).translate(0, core, 0).rotateCentered(-turned * 0.5f, Axis.Y)
            .rotateCentered(open * 1.01f, Axis.Z).extractRenderState());
        state.parts.add(part(STAR, block, LightCoordsUtil.FULL_BRIGHT).translate(0.5f, 0.5f + high, 0.5f).rotateY(time * 0.02f).rotateZ(0.61f)
            .rotateX(Mth.PI / 4).scale(size, size, size).translate(-0.5f, -0.5f, -0.5f).extractRenderState());

        state.glow = open > 0 ? 0.8f + wave * 0.08f : 0;
        state.colour = ARGB.color(0.4f * open, LIGHT);
        state.middle.set(0.5f).add(facing.step().mul(high));
    }

    /** A part as if the dome stood up, turned to where it faces. */
    private static SuperByteBuffer part(PartialModel model, BlockState block, int light) {
        return CachedBuffers.partial(model, block).light(light).translate(0.5f, 0.5f, 0.5f)
            .rotate(block.getValue(VoidDomeBlock.FACING).getRotation()).translate(-0.5f, -0.5f, -0.5f);
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector queue, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : state.parts)
            part.submit(poses, queue);
        if (state.glow == 0)
            return;
        float size = state.glow;
        int colour = state.colour;
        poses.pushPose();
        poses.translate(state.middle.x, state.middle.y, state.middle.z);
        poses.rotate(camera.orientation);
        queue.submitCustomGeometry(poses, UnstableMatterRenderTypes.LIGHT, (pose, buffer) -> {
            corner(pose, buffer, size, -1, -1, colour);
            corner(pose, buffer, size, 1, -1, colour);
            corner(pose, buffer, size, 1, 1, colour);
            corner(pose, buffer, size, -1, 1, colour);
        });
        poses.popPose();
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float size, float u, float v, int colour) {
        buffer.addVertex(pose, u * size, v * size, 0).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
