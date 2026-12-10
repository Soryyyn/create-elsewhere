package io.github.soryyyn.sticky.client.coil;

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
import io.github.soryyyn.sticky.coil.CoilCouplingBlock;
import io.github.soryyyn.sticky.coil.CoilCouplingBlockEntity;
import io.github.soryyyn.sticky.coil.CoilShaftCable;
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
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A Coil Shaft end: Create's shaft turning through it, a blob of slime clinging to its end, and, from the end that
 * draws it, the cable to the other end: a shaft (Create's axle texture) turning inside a sagging sheath of slime that
 * turns with it, wobbles as it goes and hangs heavy underneath, with drops of goo stretching off it until they let go.
 */
public class CoilCouplingRenderer implements BlockEntityRenderer<CoilCouplingBlockEntity, CoilCouplingRenderer.State> {
    /** The shaft inside: Create's axle, unless {@code create_sticky:block/coil_shaft/core} is painted. */
    private static final StitchedSprite AXLE = new StitchedSprite(Identifier.parse("create:block/axis"));
    private static final StitchedSprite CORE = new StitchedSprite(CreateSticky.asResource("block/coil_shaft/core"));
    /** The goo round it: slime, unless {@code create_sticky:block/coil_shaft/goo} is painted. */
    private static final StitchedSprite SLIME = new StitchedSprite(Identifier.parse("minecraft:block/slime_block"));
    private static final StitchedSprite GOO = new StitchedSprite(CreateSticky.asResource("block/coil_shaft/goo"));
    /** Half the shaft's width: 4 px across, as Create's shaft. */
    private static final float CORE_HALF = 2f / 16;
    /** The goo's radius: a coat about 7 px across, thicker in globs. */
    private static final float GOO_RADIUS = 3.5f / 16;
    private static final int GOO_SIDES = 8;
    /** How much of what's behind the goo shows through it, out of 255, over slime's own (255: as slime). */
    private static final int GOO_ALPHA = 0xA0;
    /** A glob of goo sits on the cable every this many blocks, a drop hanging from it until it lets go. */
    private static final double GLOB_EVERY = 2.4;
    /** Ticks from a drop starting to hang until it lets go. */
    private static final float DRIP_TICKS = 90;
    /** Cable pieces per block of length: each piece shows a quarter of the textures. */
    private static final int PIECES_PER_BLOCK = 4;

    public CoilCouplingRenderer(BlockEntityRendererProvider.Context context) {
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
    public void extractRenderState(CoilCouplingBlockEntity coupling, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(coupling, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = coupling.getBlockState();
        state.facing = blockState.getValue(CoilCouplingBlock.FACING);
        int light = level != null ? LightCoordsUtil.getLightCoords(level, coupling.getBlockPos())
            : LightCoordsUtil.FULL_BRIGHT;
        int tint = KineticBlockEntityRenderer.getTintColor(coupling);
        state.shaftBack = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, state.facing.getOpposite())
            .cardinalLighting(lighting).light(light).color(tint).extractRenderState();
        state.shaftFront = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, state.facing)
            .cardinalLighting(lighting).light(light).color(tint).extractRenderState();
        state.blob = CachedBuffers.partial(StickyPartialModels.COIL_COUPLING_CUFF, blockState).cardinalLighting(lighting)
            .light(light).extractRenderState();
        float time = AnimationTickHolder.getRenderTime(level);
        Direction.Axis axis = state.facing.getAxis();
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, axis, coupling.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, coupling.getSpeed()) + offset) % 360;
        state.cable = null;
        CoilShaftCable cable = coupling.drawsCable() ? coupling.cable() : null;
        if (cable != null && level != null)
            state.cable = Cable.of(cable, coupling.getBlockPos(), level,
                state.angle * state.facing.getAxisDirection().getStep(), time);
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
            for (Tube goo : state.cable.goo())
                collector.submitCustomGeometry(poseStack, RenderTypes.translucentMovingBlock(), goo);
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
     * The cable as rings along it: each ring is turned about the cable by the shafts' angle, and its sides follow the
     * curve without twisting (each ring's are carried on from the last).
     */
    record Cable(Tube core, List<Tube> goo) {
        static Cable of(CoilShaftCable cable, BlockPos origin, Level level, float spinDegrees, float time) {
            int pieces = Math.max(4, Mth.ceil(cable.length() * PIECES_PER_BLOCK));
            Vec3 base = Vec3.atLowerCornerOf(origin);
            Vec3[] points = new Vec3[pieces + 1];
            for (int i = 0; i <= pieces; i++)
                points[i] = cable.at(i / (double) pieces);
            Vector3f[][] coreRings = new Vector3f[pieces + 1][4];
            Vector3f[][] coreNormals = new Vector3f[pieces + 1][4];
            Vector3f[][] gooRings = new Vector3f[pieces + 1][GOO_SIDES];
            Vector3f[][] gooNormals = new Vector3f[pieces + 1][GOO_SIDES];
            int[] lights = new int[pieces + 1];
            Vec3[] bottoms = new Vec3[pieces + 1];
            double[] alongs = new double[pieces + 1];
            Vec3 side = null;
            float spin = spinDegrees * Mth.DEG_TO_RAD;
            double along = 0;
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
                if (i > 0)
                    along += points[i].distanceTo(points[i - 1]);
                Vec3 centre = points[i].subtract(base);
                for (int k = 0; k < 4; k++) {
                    double phi = Math.PI / 4 + k * Math.PI / 2;
                    Vec3 out = a.scale(Math.cos(phi)).add(b.scale(Math.sin(phi)));
                    coreRings[i][k] = vec(centre.add(out.scale(CORE_HALF * Math.sqrt(2))));
                    double mid = phi + Math.PI / 4;
                    coreNormals[i][k] = vec(a.scale(Math.cos(mid)).add(b.scale(Math.sin(mid))));
                }
                // the goo: swells and thins in slow waves along it, lumpy round it, and droops; thinner at the ends
                double ends = Math.min(1, Math.min(i, pieces - i) / (double) PIECES_PER_BLOCK);
                Vec3 droop = new Vec3(0, -1.0 / 16 * ends, 0);
                for (int k = 0; k < GOO_SIDES; k++) {
                    double phi = k * Math.PI * 2 / GOO_SIDES;
                    Vec3 out = a.scale(Math.cos(phi)).add(b.scale(Math.sin(phi)));
                    // heavier underneath: the goo hangs off the shaft; globs swell it here and there
                    double under = Math.max(0, -out.y) * 0.3 * ends;
                    double swell = 0.85 + 0.15 * ends + ends * (0.75 * glob(along)
                        + 0.07 * Math.sin(phi * 3 + along * 5.3 + time * 0.04)
                        + 0.05 * Math.sin(along * 3.1 - time * 0.09)) + under;
                    gooRings[i][k] = vec(centre.add(droop).add(out.scale(GOO_RADIUS * swell)));
                    gooNormals[i][k] = vec(out);
                }
                bottoms[i] = centre.add(droop).add(0, -GOO_RADIUS * (1.05 + 0.75 * glob(along) + 0.3), 0);
                alongs[i] = along;
                lights[i] = LightCoordsUtil.getLightCoords(level, BlockPos.containing(points[i]));
            }
            TextureAtlasSprite core = sprite(CORE, AXLE);
            TextureAtlasSprite goo = sprite(GOO, SLIME);
            int gooColor = GOO_ALPHA << 24 | 0xFFFFFF;
            List<Tube> gooParts = new ArrayList<>();
            // the axle's side is the middle 4 px of Create's texture; the goo uses slime's inner 10 px
            gooParts.add(new Tube(gooRings, gooNormals, lights, goo, 3 / 16f, 13 / 16f, gooColor, true));
            // a drop of goo hanging from each glob, stretching until it lets go and starting again
            double length = alongs[pieces];
            for (double at = GLOB_EVERY / 2; at < length - 0.5; at += GLOB_EVERY) {
                int i = 0;
                while (i < pieces && alongs[i + 1] < at)
                    i++;
                float grown = Mth.frac(time / DRIP_TICKS + (float) Mth.frac(at * 0.37 + 0.13));
                gooParts.add(drip(bottoms[i], lights[i], goo, gooColor, grown));
            }
            return new Cable(new Tube(coreRings, coreNormals, lights, core, 6 / 16f, 10 / 16f, -1, false), gooParts);
        }

        /** A drop hanging from top: a neck that thins as it stretches, a round drop at its end. */
        private static Tube drip(Vec3 top, int light, TextureAtlasSprite sprite, int color, float grown) {
            float stretch = grown * grown;
            double length = 1.5 / 16 + stretch * 5.5 / 16;
            double[] downs = {-0.8 / 16, 0, length * 0.55, length * 0.8, length, length + 1.2 / 16};
            double[] radii = {2.2 / 16, 1.6 / 16, (1.0 - 0.45 * stretch) / 16, (1.6 + 0.4 * stretch) / 16,
                (1.4 + 0.4 * stretch) / 16, 0};
            int sides = 6;
            Vector3f[][] rings = new Vector3f[downs.length][sides];
            Vector3f[][] normals = new Vector3f[downs.length][sides];
            int[] lights = new int[downs.length];
            for (int r = 0; r < downs.length; r++) {
                for (int k = 0; k < sides; k++) {
                    // round the ring the way that faces the quads outwards, going down
                    double phi = k * Math.PI * 2 / sides;
                    double x = Math.cos(phi), z = Math.sin(phi);
                    rings[r][k] = new Vector3f((float) (top.x + x * radii[r]), (float) (top.y - downs[r]),
                        (float) (top.z + z * radii[r]));
                    normals[r][k] = new Vector3f((float) x, r == downs.length - 1 ? -1 : 0, (float) z).normalize();
                }
                lights[r] = light;
            }
            return new Tube(rings, normals, lights, sprite, 5 / 16f, 11 / 16f, color, true);
        }

        /** How swollen the goo is this far along: a glob every {@link #GLOB_EVERY} blocks, 0 between, 1 at its middle. */
        private static double glob(double along) {
            double c = Math.cos((along / GLOB_EVERY - 0.5) * Math.PI * 2);
            return c > 0 ? c * c * c : 0;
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
