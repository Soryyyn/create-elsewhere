package io.github.soryyyn.sticky.client.coil;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.client.StickyPartialModels;
import io.github.soryyyn.sticky.coil.CoilCouplingBlock;
import io.github.soryyyn.sticky.coil.CoilCouplingBlockEntity;
import io.github.soryyyn.sticky.coil.CoilShaftCable;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A Coil Shaft end: the shaft turning through it with the cuff on its end, and, from the end that draws it, the cable
 * hanging to the other end: a slim slime-sheathed tube that turns with the shafts.
 */
public class CoilCouplingRenderer implements BlockEntityRenderer<CoilCouplingBlockEntity, CoilCouplingRenderer.State> {
    private static final Identifier CABLE_TEXTURE = CreateSticky.asResource("textures/block/coil_shaft/cable.png");
    private static final RenderType CABLE = RenderTypes.entitySolid(CABLE_TEXTURE);
    /** Half the cable's width: it is 4 px across. */
    private static final float RADIUS = 2.83f / 16;
    /** Cable pieces per block of length. */
    private static final int PIECES_PER_BLOCK = 4;

    public CoilCouplingRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftBack;
        SuperByteBufferRenderState shaftFront;
        SuperByteBufferRenderState cuff;
        Direction facing;
        float angle;
        @Nullable Cable cable;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CoilCouplingBlockEntity coupling, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(coupling, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = coupling.getBlockState();
        state.facing = blockState.getValue(CoilCouplingBlock.FACING);
        int light = state.lightCoords;
        int tint = KineticBlockEntityRenderer.getTintColor(coupling);
        state.shaftBack = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, state.facing.getOpposite())
            .cardinalLighting(lighting).light(light).color(tint).extractRenderState();
        state.shaftFront = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, state.facing)
            .cardinalLighting(lighting).light(light).color(tint).extractRenderState();
        state.cuff = CachedBuffers.partial(StickyPartialModels.COIL_COUPLING_CUFF, blockState).cardinalLighting(lighting)
            .light(light).extractRenderState();
        float time = AnimationTickHolder.getRenderTime(level);
        Direction.Axis axis = state.facing.getAxis();
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, axis, coupling.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, coupling.getSpeed()) + offset) % 360;
        state.cable = null;
        CoilShaftCable cable = coupling.drawsCable() ? coupling.cable() : null;
        if (cable != null && level != null)
            state.cable = Cable.of(cable, coupling.getBlockPos(), level,
                state.angle * state.facing.getAxisDirection().getStep());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(state.facing.getAxis(), Mth.DEG_TO_RAD * state.angle);
        state.shaftBack.submit(poseStack, collector);
        state.shaftFront.submit(poseStack, collector);
        poseStack.pushPose();
        // the cuff is modelled on the top end: turn it onto the end the cable leaves
        switch (state.facing) {
            case DOWN -> poseStack.rotateCentered(Direction.Axis.X, Mth.PI);
            case NORTH -> poseStack.rotateCentered(Direction.Axis.X, -Mth.HALF_PI);
            case SOUTH -> poseStack.rotateCentered(Direction.Axis.X, Mth.HALF_PI);
            case EAST -> poseStack.rotateCentered(Direction.Axis.Z, -Mth.HALF_PI);
            case WEST -> poseStack.rotateCentered(Direction.Axis.Z, Mth.HALF_PI);
            default -> {
            }
        }
        state.cuff.submit(poseStack, collector);
        poseStack.popPose();
        poseStack.popPose();
        if (state.cable != null)
            collector.submitCustomGeometry(poseStack, CABLE, state.cable);
    }

    /** The cable reaches far past its block. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    /**
     * The cable as a square tube: rings of four corners along it, each ring turned about the cable by the shafts'
     * angle. The rings follow the curve without twisting (each one's sides are carried on from the last).
     */
    record Cable(Vector3f[][] rings, float[] v, int[] lights) implements SubmitNodeCollector.CustomGeometryRenderer {
        static Cable of(CoilShaftCable cable, BlockPos origin, Level level, float spinDegrees) {
            int pieces = Math.max(4, Mth.ceil(cable.length() * PIECES_PER_BLOCK));
            Vec3 base = Vec3.atLowerCornerOf(origin);
            Vec3[] points = new Vec3[pieces + 1];
            for (int i = 0; i <= pieces; i++)
                points[i] = cable.at(i / (double) pieces);
            Vector3f[][] rings = new Vector3f[pieces + 1][4];
            float[] v = new float[pieces + 1];
            int[] lights = new int[pieces + 1];
            Vec3 side = null;
            float spin = spinDegrees * Mth.DEG_TO_RAD;
            double length = 0;
            for (int i = 0; i <= pieces; i++) {
                Vec3 tangent = points[Math.min(pieces, i + 1)].subtract(points[Math.max(0, i - 1)]).normalize();
                if (side == null) {
                    Vec3 ref = Math.abs(tangent.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                    side = ref.subtract(tangent.scale(ref.dot(tangent))).normalize();
                } else {
                    side = side.subtract(tangent.scale(side.dot(tangent))).normalize();
                }
                Vec3 other = tangent.cross(side);
                // turned with the shaft
                Vec3 a = side.scale(Mth.cos(spin)).add(other.scale(Mth.sin(spin)));
                Vec3 b = tangent.cross(a);
                Vec3 centre = points[i].subtract(base);
                for (int k = 0; k < 4; k++) {
                    double phi = Math.PI / 4 + k * Math.PI / 2;
                    Vec3 corner = centre.add(a.scale(Math.cos(phi) * RADIUS)).add(b.scale(Math.sin(phi) * RADIUS));
                    rings[i][k] = new Vector3f((float) corner.x, (float) corner.y, (float) corner.z);
                }
                if (i > 0)
                    length += points[i].distanceTo(points[i - 1]);
                v[i] = (float) length;
                lights[i] = LightCoordsUtil.getLightCoords(level, BlockPos.containing(points[i]));
            }
            return new Cable(rings, v, lights);
        }

        @Override
        public void render(PoseStack.Pose pose, VertexConsumer consumer) {
            Matrix4f matrix = pose.pose();
            Vector3f position = new Vector3f();
            Vector3f normal = new Vector3f();
            for (int i = 0; i + 1 < rings.length; i++) {
                for (int k = 0; k < 4; k++) {
                    int next = (k + 1) % 4;
                    Vector3f a0 = rings[i][k], b0 = rings[i][next], a1 = rings[i + 1][k], b1 = rings[i + 1][next];
                    // outwards: from the ring's middle through the face's middle
                    float nx = a0.x + b0.x - rings[i][(k + 2) % 4].x - rings[i][(k + 3) % 4].x;
                    float ny = a0.y + b0.y - rings[i][(k + 2) % 4].y - rings[i][(k + 3) % 4].y;
                    float nz = a0.z + b0.z - rings[i][(k + 2) % 4].z - rings[i][(k + 3) % 4].z;
                    pose.transformNormal(nx, ny, nz, normal).normalize();
                    float u0 = k / 4f, u1 = (k + 1) / 4f;
                    vertex(consumer, matrix, position, a0, u0, v[i], lights[i], normal);
                    vertex(consumer, matrix, position, a1, u0, v[i + 1], lights[i + 1], normal);
                    vertex(consumer, matrix, position, b1, u1, v[i + 1], lights[i + 1], normal);
                    vertex(consumer, matrix, position, b0, u1, v[i], lights[i], normal);
                }
            }
        }

        private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vector3f position, Vector3f at, float u,
            float v, int light, Vector3f normal) {
            matrix.transformPosition(at, position);
            consumer.addVertex(position.x, position.y, position.z, -1, u, v, OverlayTexture.NO_OVERLAY, light,
                normal.x, normal.y, normal.z);
        }
    }
}
