package io.github.soryyyn.sticky.client.slimeline;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
 * The hoses of a Slimeline Pylon (each drawn by the end with the lower position): a thin tube, one pixel across and one
 * colour, sagging between the sockets. Whether it carries shows in the ooze dripping from it, not in the tube.
 */
public class SlimelinePylonRenderer implements BlockEntityRenderer<SlimelinePylonBlockEntity, SlimelinePylonRenderer.State> {
    /** One flat ooze colour. */
    private static final Identifier TEXTURE = CreateSticky.asResource("textures/entity/slimeline.png");
    /** Half of one pixel: the tube is a pixel across. */
    private static final float RADIUS = 0.5f / 16;

    public SlimelinePylonRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        final List<Hose> hoses = new ArrayList<>();
    }

    /** One hose: its points relative to the pylon and their light. */
    static class Hose implements SubmitNodeCollector.CustomGeometryRenderer {
        final Vec3[] points;
        final int[] light;

        Hose(int segments) {
            points = new Vec3[segments + 1];
            light = new int[segments + 1];
        }

        @Override
        public void render(PoseStack.Pose pose, VertexConsumer consumer) {
            Vector3f position = new Vector3f();
            for (int i = 0; i + 1 < points.length; i++) {
                Vec3 from = points[i];
                Vec3 to = points[i + 1];
                Vec3 along = to.subtract(from);
                Vec3 side = along.cross(new Vec3(0, 1, 0));
                side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
                Vec3 up = side.cross(along).normalize();
                Vec3[] corners = {side.scale(RADIUS), up.scale(RADIUS), side.scale(-RADIUS), up.scale(-RADIUS)};
                for (int k = 0; k < 4; k++) {
                    Vec3 a = corners[k];
                    Vec3 b = corners[(k + 1) % 4];
                    Vector3f normal = pose.transformNormal((float) (a.x + b.x), (float) (a.y + b.y),
                        (float) (a.z + b.z), new Vector3f()).normalize();
                    vertex(pose, consumer, position, from.add(a), 0, 0, i, normal);
                    vertex(pose, consumer, position, from.add(b), 1, 0, i, normal);
                    vertex(pose, consumer, position, to.add(b), 1, 1, i + 1, normal);
                    vertex(pose, consumer, position, to.add(a), 0, 1, i + 1, normal);
                }
            }
        }

        private void vertex(PoseStack.Pose pose, VertexConsumer consumer, Vector3f position, Vec3 at, float u, float v,
            int point, Vector3f normal) {
            position.set((float) at.x, (float) at.y, (float) at.z).mulPosition(pose.pose());
            consumer.addVertex(position.x, position.y, position.z, 0xFFFFFFFF, u, v, OverlayTexture.NO_OVERLAY,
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
        for (SlimelinePylonBlockEntity.Hose hose : pylon.hoses()) {
            if (!pylon.draws(hose))
                continue;
            Vec3 from = SlimelinePylonBlockEntity.socket(pos);
            Vec3 to = SlimelinePylonBlockEntity.socket(pos.offset(hose.offset()));
            int segments = Math.max(4, Mth.ceil(from.distanceTo(to) * 1.5));
            Hose shape = new Hose(segments);
            for (int i = 0; i <= segments; i++) {
                Vec3 at = SlimelinePylonBlockEntity.along(from, to, i / (double) segments);
                shape.points[i] = at.subtract(origin);
                BlockPos lightAt = BlockPos.containing(at);
                shape.light[i] = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, lightAt),
                    level.getBrightness(LightLayer.SKY, lightAt));
            }
            state.hoses.add(shape);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Hose hose : state.hoses)
            collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(TEXTURE), hose);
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
