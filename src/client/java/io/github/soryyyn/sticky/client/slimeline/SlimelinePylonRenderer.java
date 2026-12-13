package io.github.soryyyn.sticky.client.slimeline;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The hoses of a Slimeline Pylon (each drawn by the end with the lower position): a see-through tube sagging between
 * the sockets, green where it holds ooze and clear where it is still empty, the ooze pulsing along while it carries.
 */
public class SlimelinePylonRenderer implements BlockEntityRenderer<SlimelinePylonBlockEntity, SlimelinePylonRenderer.State> {
    /** Top half: the ooze; bottom half: the empty hose. Four faces across, one block along. */
    private static final Identifier TEXTURE = CreateSticky.asResource("textures/entity/slimeline.png");
    private static final float RADIUS = 1.5f / 16;

    public SlimelinePylonRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        final List<Hose> hoses = new ArrayList<>();
    }

    /** One hose: its points relative to the pylon, their light and shade, and which segments hold ooze. */
    static class Hose implements SubmitNodeCollector.CustomGeometryRenderer {
        final Vec3[] points;
        final int[] light;
        final int[] shade;
        final boolean[] ooze;

        Hose(int segments) {
            points = new Vec3[segments + 1];
            light = new int[segments + 1];
            shade = new int[segments + 1];
            ooze = new boolean[segments];
        }

        @Override
        public void render(PoseStack.Pose pose, VertexConsumer consumer) {
            Vector3f position = new Vector3f();
            for (int i = 0; i < ooze.length; i++) {
                Vec3 from = points[i];
                Vec3 to = points[i + 1];
                Vec3 along = to.subtract(from);
                Vec3 side = along.cross(new Vec3(0, 1, 0));
                side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
                Vec3 up = side.cross(along).normalize();
                Vec3[] corners = {side.scale(RADIUS), up.scale(RADIUS), side.scale(-RADIUS), up.scale(-RADIUS)};
                float v0 = ooze[i] ? 0 : 0.5f;
                float v1 = v0 + 0.5f;
                for (int k = 0; k < 4; k++) {
                    Vec3 a = corners[k];
                    Vec3 b = corners[(k + 1) % 4];
                    Vector3f normal = pose.transformNormal((float) (a.x + b.x), (float) (a.y + b.y),
                        (float) (a.z + b.z), new Vector3f()).normalize();
                    float u0 = k * 0.25f;
                    float u1 = u0 + 0.25f;
                    vertex(pose, consumer, position, from.add(a), u0, v0, i, normal);
                    vertex(pose, consumer, position, from.add(b), u1, v0, i, normal);
                    vertex(pose, consumer, position, to.add(b), u1, v1, i + 1, normal);
                    vertex(pose, consumer, position, to.add(a), u0, v1, i + 1, normal);
                }
            }
        }

        private void vertex(PoseStack.Pose pose, VertexConsumer consumer, Vector3f position, Vec3 at, float u, float v,
            int point, Vector3f normal) {
            position.set((float) at.x, (float) at.y, (float) at.z).mulPosition(pose.pose());
            int grey = shade[point];
            int color = 0xFF000000 | grey << 16 | grey << 8 | grey;
            consumer.addVertex(position.x, position.y, position.z, color, u, v, OverlayTexture.NO_OVERLAY,
                light[point], normal.x, normal.y, normal.z);
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SlimelinePylonBlockEntity pylon, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(pylon, state, crumbling);
        state.hoses.clear();
        BlockPos pos = pylon.getBlockPos();
        Vec3 origin = Vec3.atLowerCornerOf(pos);
        float time = AnimationTickHolder.getRenderTime(level);
        boolean flowing = pylon.report().flowing();
        for (SlimelinePylonBlockEntity.Hose hose : pylon.hoses()) {
            if (!pylon.draws(hose))
                continue;
            Vec3 from = SlimelinePylonBlockEntity.socket(pos);
            Vec3 to = SlimelinePylonBlockEntity.socket(pos.offset(hose.offset()));
            double length = from.distanceTo(to);
            int segments = Math.max(4, Mth.ceil(length * 1.5));
            Hose shape = new Hose(segments);
            float fill = hose.fill();
            for (int i = 0; i <= segments; i++) {
                double t = i / (double) segments;
                Vec3 at = SlimelinePylonBlockEntity.along(from, to, t);
                shape.points[i] = at.subtract(origin);
                BlockPos lightAt = BlockPos.containing(at);
                shape.light[i] = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, lightAt),
                    level.getBrightness(LightLayer.SKY, lightAt));
                float pulse = flowing ? Mth.sin(time * 0.35f - (float) (t * length) * 0.9f) : 0;
                shape.shade[i] = (int) (215 + 40 * Math.max(0, pulse));
            }
            for (int i = 0; i < segments; i++) {
                double middle = (i + 0.5) / segments;
                // it fills from the end the ooze came in at
                shape.ooze[i] = hose.full() || (hose.fromHere() ? middle <= fill : middle >= 1 - fill);
            }
            state.hoses.add(shape);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Hose hose : state.hoses)
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE), hose);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
