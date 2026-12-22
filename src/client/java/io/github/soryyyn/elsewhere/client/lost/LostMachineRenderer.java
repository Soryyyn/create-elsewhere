package io.github.soryyyn.elsewhere.client.lost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.lost.LostMachineBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Draws the shaft behind a lost machine and the parts of it that move ({@link LostMachineParts}). */
public class LostMachineRenderer<T extends KineticBlockEntity> implements BlockEntityRenderer<T, LostMachineRenderer.State> {
    private final Parts<T> parts;

    public LostMachineRenderer(Parts<T> parts) {
        this.parts = parts;
    }

    @FunctionalInterface
    public interface Parts<T> {
        /** @param turned how far its shaft has turned, in radians */
        void add(T machine, float time, float turned, Canvas canvas);
    }

    /** Takes the parts of a machine as if it stood up, and turns them to where it faces. */
    public static final class Canvas {
        private final State state;
        private final @Nullable Direction facing;

        private Canvas(State state) {
            this.state = state;
            facing = facing(state);
        }

        public void part(PartialModel model, UnaryOperator<SuperByteBuffer> moved) {
            part(model, state.lightCoords, moved);
        }

        public void bright(PartialModel model, UnaryOperator<SuperByteBuffer> moved) {
            part(model, LightCoordsUtil.FULL_BRIGHT, moved);
        }

        /** Light round a spot this high in the machine. */
        public void glow(float high, float size, int colour) {
            Vector3f at = new Vector3f(0.5f, 0.5f, 0.5f);
            if (facing != null)
                at.add(facing.step().mul(high - 0.5f));
            state.glows.add(new Glow(at, size, colour));
        }

        /** Light on a block near it. */
        public void shine(BlockPos block, int colour) {
            state.shining.add(new Shine(block.subtract(state.blockPos), colour));
        }

        private void part(PartialModel model, int light, UnaryOperator<SuperByteBuffer> moved) {
            SuperByteBuffer buffer = CachedBuffers.partial(model, state.block).light(light);
            if (facing != null)
                buffer.translate(0.5f, 0.5f, 0.5f).rotate(facing.getRotation()).translate(-0.5f, -0.5f, -0.5f);
            state.parts.add(moved.apply(buffer).extractRenderState());
        }
    }

    private record Glow(Vector3f at, float size, int colour) {
    }

    private record Shine(BlockPos at, int colour) {
    }

    public static class State extends BlockEntityRenderState {
        private final List<SuperByteBufferRenderState> parts = new ArrayList<>();
        private final List<Glow> glows = new ArrayList<>();
        private final List<Shine> shining = new ArrayList<>();
        private BlockState block;
    }

    private static @Nullable Direction facing(State state) {
        return state.block.getOptionalValue(LostMachineBlock.FACING).orElse(null);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T machine, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(machine, state, crumbling);
        state.block = machine.getBlockState();
        state.parts.clear();
        state.glows.clear();
        state.shining.clear();
        float time = AnimationTickHolder.getRenderTime(level);
        float turned = time * machine.getSpeed() * 0.3f % 360 * Mth.DEG_TO_RAD;
        Direction facing = facing(state);
        if (facing != null)
            state.parts.add(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state.block, facing.getOpposite())
                .light(state.lightCoords).rotateCentered(turned, facing.getAxis()).extractRenderState());
        parts.add(machine, time, turned, new Canvas(state));
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector queue, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : state.parts)
            part.submit(poses, queue);
        for (Glow glow : state.glows) {
            poses.pushPose();
            poses.translate(glow.at.x, glow.at.y, glow.at.z);
            poses.rotate(camera.orientation);
            queue.submitCustomGeometry(poses, UnstableMatterRenderTypes.LIGHT, (pose, buffer) -> {
                corner(pose, buffer, -glow.size, -glow.size, 0, -1, -1, glow.colour);
                corner(pose, buffer, glow.size, -glow.size, 0, 1, -1, glow.colour);
                corner(pose, buffer, glow.size, glow.size, 0, 1, 1, glow.colour);
                corner(pose, buffer, -glow.size, glow.size, 0, -1, 1, glow.colour);
            });
            poses.popPose();
        }
        if (!state.shining.isEmpty())
            queue.submitCustomGeometry(poses, UnstableMatterRenderTypes.LIGHT, (pose, buffer) -> {
                for (Shine shine : state.shining)
                    for (Direction side : Direction.values())
                        face(pose, buffer, shine, side);
            });
    }

    private static void face(PoseStack.Pose pose, VertexConsumer buffer, Shine shine, Direction side) {
        Vector3f out = side.step().mul(0.505f), u = (side.getAxis() == Direction.Axis.Y ? Direction.EAST : Direction.UP).step().mul(0.5f),
            v = side.step().cross(u);
        for (int i = 0; i < 4; i++) {
            int a = i == 0 || i == 3 ? -1 : 1, b = i < 2 ? -1 : 1;
            corner(pose, buffer, shine.at.getX() + 0.5f + out.x + a * u.x + b * v.x, shine.at.getY() + 0.5f + out.y + a * u.y + b * v.y,
                shine.at.getZ() + 0.5f + out.z + a * u.z + b * v.z, a * 0.45f, b * 0.45f, shine.colour);
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int colour) {
        buffer.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
            .setNormal(pose, 0, 1, 0);
    }
}
