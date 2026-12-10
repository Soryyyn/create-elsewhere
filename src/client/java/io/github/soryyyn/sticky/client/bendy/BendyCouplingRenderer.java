package io.github.soryyyn.sticky.client.bendy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.StitchedSprite;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.client.StickyPartialModels;
import io.github.soryyyn.sticky.bendy.BendyCouplingBlock;
import io.github.soryyyn.sticky.bendy.BendyCouplingBlockEntity;
import io.github.soryyyn.sticky.bendy.BendyShaftCable;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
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
 * A Bendy Shaft end: Create's shaft turning through it with a square collar of slime on its end, and, from the end that
 * draws it, the cable to the other end: a shaft drawn out of a slime block, Create's axle inside a square shell of
 * slime, both turning together. The shell swells and thins in slow waves and hangs a little below the shaft in the
 * middle. The cable is twisted a little along its length so it meets the far shaft square on.
 */
public class BendyCouplingRenderer implements BlockEntityRenderer<BendyCouplingBlockEntity, BendyCouplingRenderer.State> {
    /** The shaft inside: Create's axle, unless {@code create_sticky:block/bendy_shaft/core} is painted. */
    private static final StitchedSprite AXLE = new StitchedSprite(Identifier.parse("create:block/axis"));
    private static final StitchedSprite CORE = new StitchedSprite(CreateSticky.asResource("block/bendy_shaft/core"));
    /** The goo round it: slime, unless {@code create_sticky:block/bendy_shaft/goo} is painted. */
    private static final StitchedSprite SLIME = new StitchedSprite(Identifier.parse("minecraft:block/slime_block"));
    private static final StitchedSprite GOO = new StitchedSprite(CreateSticky.asResource("block/bendy_shaft/goo"));
    /** Half the shaft's width: 4 px across, as Create's shaft. */
    private static final float CORE_HALF = 2f / 16;
    /** Half the slime shell's width: 8 px across. */
    private static final float SHELL_HALF = 4f / 16;
    /** How much the shell swells and thins as slow waves run along it, as a share of its width. */
    private static final float WOBBLE = 0.06f;
    /** How far the shell hangs below the shaft in the middle of the cable. */
    private static final float DROOP = 0.6f / 16;
    /** Cable pieces per block of length: each piece shows a quarter of the textures. */
    private static final int PIECES_PER_BLOCK = 4;

    public BendyCouplingRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** Loads the sprites' class before the atlases are stitched. */
    public static void init() {
    }

    private static TextureAtlasSprite sprite(StitchedSprite own, StitchedSprite fallback) {
        TextureAtlasSprite sprite = own.get();
        return sprite == null || sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())
            ? fallback.get() : sprite;
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftBack;
        SuperByteBufferRenderState shaftFront;
        SuperByteBufferRenderState blob;
        Direction facing;
        float angle;
        @Nullable Cable cable;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BendyCouplingBlockEntity coupling, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(coupling, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = coupling.getBlockState();
        state.facing = blockState.getValue(BendyCouplingBlock.FACING);
        int light = level != null ? LightCoordsUtil.getLightCoords(level, coupling.getBlockPos())
            : LightCoordsUtil.FULL_BRIGHT;
        int tint = KineticBlockEntityRenderer.getTintColor(coupling);
        state.shaftBack = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, state.facing.getOpposite())
            .cardinalLighting(lighting).light(light).color(tint).extractRenderState();
        state.shaftFront = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, state.facing)
            .cardinalLighting(lighting).light(light).color(tint).extractRenderState();
        state.blob = CachedBuffers.partial(StickyPartialModels.BENDY_COUPLING_CUFF, blockState).cardinalLighting(lighting)
            .light(light).extractRenderState();
        float time = AnimationTickHolder.getRenderTime(level);
        Direction.Axis axis = state.facing.getAxis();
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, axis, coupling.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, coupling.getSpeed()) + offset) % 360;
        state.cable = null;
        BendyShaftCable cable = coupling.drawsCable() ? coupling.cable() : null;
        if (cable != null && level != null && coupling.other() != null) {
            // the far shaft's angle, to meet it square on: only where it turns the same way about the cable, as it
            // does unless both shafts face the same way
            BlockPos farPos = coupling.other();
            BlockState far = level.getBlockState(farPos);
            Direction farFace = null;
            float farAngle = 0;
            if (level.getBlockEntity(farPos) instanceof BendyCouplingBlockEntity farEnd
                && far.hasProperty(BendyCouplingBlock.FACING) && far.getValue(BendyCouplingBlock.FACING) != state.facing) {
                farFace = far.getValue(BendyCouplingBlock.FACING);
                farAngle = KineticBlockEntityRenderer.getProgress(time, farEnd.getSpeed())
                    + KineticBlockEntityVisual.rotationOffset(far, farFace.getAxis(), farPos);
            }
            state.cable = Cable.of(cable, coupling.getBlockPos(), level,
                state.angle * state.facing.getAxisDirection().getStep(), time, farFace, farAngle);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(state.facing.getAxis(), Mth.DEG_TO_RAD * state.angle);
        state.shaftBack.submit(poseStack, collector);
        state.shaftFront.submit(poseStack, collector);
        // the blob is modelled on the top end: turn it onto the end the cable leaves
        switch (state.facing) {
            case DOWN -> poseStack.rotateCentered(Direction.Axis.X, Mth.PI);
            case NORTH -> poseStack.rotateCentered(Direction.Axis.X, -Mth.HALF_PI);
            case SOUTH -> poseStack.rotateCentered(Direction.Axis.X, Mth.HALF_PI);
            case EAST -> poseStack.rotateCentered(Direction.Axis.Z, -Mth.HALF_PI);
            case WEST -> poseStack.rotateCentered(Direction.Axis.Z, Mth.HALF_PI);
            default -> {
            }
        }
        state.blob.submit(RenderTypes.translucentMovingBlock(), poseStack, collector);
        poseStack.popPose();
        if (state.cable != null) {
            collector.submitCustomGeometry(poseStack, RenderTypes.solidMovingBlock(), state.cable.core());
            collector.submitCustomGeometry(poseStack, RenderTypes.translucentMovingBlock(), state.cable.shell());
        }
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
     * The cable as square rings along it: each ring is turned about the cable by the shafts' angle, and its sides follow
     * the curve without twisting (each ring's are carried on from the last), then twisted by up to an eighth of a turn
     * along the way to meet the far shaft's square.
     */
    record Cable(Tube core, Tube shell) {
        static Cable of(BendyShaftCable cable, BlockPos origin, Level level, float spinDegrees, float time,
            @Nullable Direction farFace, float farDegrees) {
            int pieces = Math.max(4, Mth.ceil(cable.length() * PIECES_PER_BLOCK));
            Vec3 base = Vec3.atLowerCornerOf(origin);
            Vec3[] points = new Vec3[pieces + 1];
            for (int i = 0; i <= pieces; i++)
                points[i] = cable.at(i / (double) pieces);
            Vec3[] tangents = new Vec3[pieces + 1];
            Vec3[] sides = new Vec3[pieces + 1];
            for (int i = 0; i <= pieces; i++) {
                Vec3 tangent = points[Math.min(pieces, i + 1)].subtract(points[Math.max(0, i - 1)]).normalize();
                Vec3 side;
                if (i == 0) {
                    Vec3 ref = Math.abs(tangent.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                    side = ref.subtract(tangent.scale(ref.dot(tangent))).normalize();
                } else {
                    side = sides[i - 1].subtract(tangent.scale(sides[i - 1].dot(tangent))).normalize();
                }
                tangents[i] = tangent;
                sides[i] = side;
            }
            float spin = spinDegrees * Mth.DEG_TO_RAD;
            double twist = 0;
            if (farFace != null) {
                Vec3 tangent = tangents[pieces];
                Vec3 end = turned(sides[pieces], tangent, spin);
                Vec3 square = farSquare(farFace.getAxis(), farDegrees * Mth.DEG_TO_RAD);
                double mismatch = Math.atan2(end.cross(square).dot(tangent), end.dot(square));
                // a square looks the same every quarter turn: twist by the least that lines them up
                twist = mismatch - Math.round(mismatch / (Math.PI / 2)) * (Math.PI / 2);
            }
            Vector3f[][] coreRings = new Vector3f[pieces + 1][4];
            Vector3f[][] coreNormals = new Vector3f[pieces + 1][4];
            Vector3f[][] shellRings = new Vector3f[pieces + 1][4];
            Vector3f[][] shellNormals = new Vector3f[pieces + 1][4];
            int[] lights = new int[pieces + 1];
            double along = 0;
            for (int i = 0; i <= pieces; i++) {
                Vec3 tangent = tangents[i];
                Vec3 a = turned(sides[i], tangent, spin + twist * i / pieces);
                Vec3 b = tangent.cross(a);
                if (i > 0)
                    along += points[i].distanceTo(points[i - 1]);
                Vec3 centre = points[i].subtract(base);
                // the shell: as the shaft, with slow waves running along it and a little droop, none at the ends
                double ends = Math.min(1, Math.min(i, pieces - i) / (double) PIECES_PER_BLOCK);
                double shellHalf = SHELL_HALF * (1 + ends * WOBBLE * Math.sin(along * 2.4 - time * 0.08));
                Vec3 shellCentre = centre.add(0, -DROOP * ends, 0);
                for (int k = 0; k < 4; k++) {
                    double phi = Math.PI / 4 + k * Math.PI / 2;
                    Vec3 corner = a.scale(Math.cos(phi)).add(b.scale(Math.sin(phi))).scale(Math.sqrt(2));
                    double mid = phi + Math.PI / 4;
                    Vector3f normal = vec(a.scale(Math.cos(mid)).add(b.scale(Math.sin(mid))));
                    coreRings[i][k] = vec(centre.add(corner.scale(CORE_HALF)));
                    coreNormals[i][k] = normal;
                    shellRings[i][k] = vec(shellCentre.add(corner.scale(shellHalf)));
                    shellNormals[i][k] = normal;
                }
                lights[i] = LightCoordsUtil.getLightCoords(level, BlockPos.containing(points[i]));
            }
            // the axle's side is the middle 4 px of Create's texture; the shell's sides the middle 8 px of slime's
            return new Cable(new Tube(coreRings, coreNormals, lights, sprite(CORE, AXLE), 6 / 16f, 10 / 16f, -1, false),
                new Tube(shellRings, shellNormals, lights, sprite(GOO, SLIME), 4 / 16f, 12 / 16f, -1, false));
        }

        /** side turned by angle (radians) about tangent, the way a shaft turns about it. */
        private static Vec3 turned(Vec3 side, Vec3 tangent, double angle) {
            return side.scale(Math.cos(angle)).add(tangent.cross(side).scale(Math.sin(angle)));
        }

        /** One side of a Create shaft's square along axis, turned by angle (radians) the way it turns. */
        private static Vec3 farSquare(Direction.Axis axis, double angle) {
            Vec3 along = Vec3.atLowerCornerOf(Direction.get(Direction.AxisDirection.POSITIVE, axis).getUnitVec3i());
            Vec3 side = axis == Direction.Axis.Y ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            return turned(side, along, angle);
        }

        private static Vector3f vec(Vec3 v) {
            return new Vector3f((float) v.x, (float) v.y, (float) v.z);
        }
    }

    /**
     * A tube of quads between rings; across, each side shows its share of the sprite from u0 to u1, and along, each
     * piece a quarter of it, so the sprite repeats every block.
     */
    record Tube(Vector3f[][] rings, Vector3f[][] normals, int[] lights, TextureAtlasSprite sprite, float u0, float u1,
        int color, boolean smooth) implements SubmitNodeCollector.CustomGeometryRenderer {
        @Override
        public void render(PoseStack.Pose pose, VertexConsumer consumer) {
            Matrix4f matrix = pose.pose();
            Vector3f position = new Vector3f();
            Vector3f normal = new Vector3f();
            int sides = rings[0].length;
            for (int i = 0; i + 1 < rings.length; i++) {
                float v0 = (i % PIECES_PER_BLOCK) / (float) PIECES_PER_BLOCK;
                float v1 = v0 + 1f / PIECES_PER_BLOCK;
                for (int k = 0; k < sides; k++) {
                    int next = (k + 1) % sides;
                    float s0 = u0 + (u1 - u0) * k / sides, s1 = u0 + (u1 - u0) * (k + 1) / sides;
                    if (!smooth) {
                        s0 = u0;
                        s1 = u1;
                    }
                    // round the ring the way that faces the quads outwards
                    vertex(consumer, matrix, pose, position, normal, rings[i][k], smooth ? normals[i][k]
                        : normals[i][k], s0, v0, lights[i]);
                    vertex(consumer, matrix, pose, position, normal, rings[i][next], smooth ? normals[i][next]
                        : normals[i][k], s1, v0, lights[i]);
                    vertex(consumer, matrix, pose, position, normal, rings[i + 1][next], smooth ? normals[i + 1][next]
                        : normals[i][k], s1, v1, lights[i + 1]);
                    vertex(consumer, matrix, pose, position, normal, rings[i + 1][k], smooth ? normals[i + 1][k]
                        : normals[i][k], s0, v1, lights[i + 1]);
                }
            }
        }

        private void vertex(VertexConsumer consumer, Matrix4f matrix, PoseStack.Pose pose, Vector3f position,
            Vector3f normal, Vector3f at, Vector3f outwards, float u, float v, int light) {
            matrix.transformPosition(at, position);
            pose.transformNormal(outwards.x, outwards.y, outwards.z, normal);
            consumer.addVertex(position.x, position.y, position.z).setColor(color).setUv(sprite.getU(u),
                sprite.getV(v)).setLight(light).setNormal(normal.x, normal.y, normal.z);
        }
    }
}
