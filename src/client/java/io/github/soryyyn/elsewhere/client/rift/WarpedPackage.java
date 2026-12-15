package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.content.logistics.box.PackageItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A package that bends: each height of it has a {@link Pose} of its own, so a package whose bottom is further along its
 * way than its top is pulled long, narrow and twisted along that way. Its faces are cut into small pieces for that.
 */
public final class WarpedPackage {
    /** Of a hovering package, next to one lying in the world. */
    static final float SIZE = 0.72f;
    /** Pieces along each edge of a face. */
    private static final int PIECES = 8;
    /** Turns the brown of cardboard into the pool's colour. */
    private static final int GLOAM_TINT = 0xFF1B1958;

    /**
     * How one height of a package is drawn.
     *
     * @param pos    the middle of the package, in pixels from the bottom of the Rift's middle
     * @param turn   in degrees
     * @param width  1 is hovering
     * @param height 1 is hovering
     * @param gloam  how far it has taken on the pool's colour, 0 to 1
     */
    public record Pose(Vec3 pos, float turn, float width, float height, float gloam) {
    }

    private record Corner(Vector3f pos, float u, float v, int colour, int light, float gloam) {
    }

    private final BakedQuad quad;
    private final Corner[][] corners = new Corner[PIECES + 1][PIECES + 1];

    private WarpedPackage(BakedQuad quad) {
        this.quad = quad;
    }

    /**
     * The faces of a package.
     *
     * @param shape  the pose for each height, from 0 at the bottom to 1 at the top
     * @param middle where the poses are measured from, in blocks
     */
    public static List<WarpedPackage> of(ItemStack stack, Function<Float, Pose> shape, Vec3 middle, int light) {
        PartialModel model = AllPartialModels.PACKAGES.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (model == null)
            return List.of();
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.get().collectParts(RandomSource.create(0), parts);
        List<WarpedPackage> faces = new ArrayList<>();
        float tall = PackageItem.getHeight(stack);
        for (BlockStateModelPart part : parts) {
            part.getQuads(null).forEach(quad -> faces.add(warp(quad, shape, middle, light, tall)));
            for (Direction side : Direction.values())
                part.getQuads(side).forEach(quad -> faces.add(warp(quad, shape, middle, light, tall)));
        }
        return faces;
    }

    private static WarpedPackage warp(BakedQuad quad, Function<Float, Pose> shape, Vec3 middle, int light, float tall) {
        WarpedPackage face = new WarpedPackage(quad);
        for (int i = 0; i <= PIECES; i++)
            for (int j = 0; j <= PIECES; j++) {
                float across = i / (float) PIECES, along = j / (float) PIECES;
                Vector3f at = lerp(quad.position0(), quad.position3(), across)
                    .lerp(lerp(quad.position1(), quad.position2(), across), along);
                Pose pose = shape.apply(Mth.clamp(at.y / tall, 0, 1));
                float wide = SIZE * pose.width;
                Vec3 off = new Vec3((at.x - 0.5) * wide, (at.y - tall / 2) * SIZE * pose.height, (at.z - 0.5) * wide)
                    .yRot(pose.turn * Mth.DEG_TO_RAD);
                face.corners[i][j] = new Corner(middle.add(pose.pos.scale(1 / 16.0)).add(off).toVector3f(),
                    uv(quad, across, along, true), uv(quad, across, along, false),
                    ARGB.srgbLerp(pose.gloam, -1, GLOAM_TINT),
                    // the pool isn't shaded, so a package as dark as the pool has to be lit as brightly
                    LightCoordsUtil.pack(Mth.lerpInt(pose.gloam, LightCoordsUtil.block(light), 15),
                        Mth.lerpInt(pose.gloam, LightCoordsUtil.sky(light), 15)), pose.gloam);
            }
        return face;
    }

    private static Vector3f lerp(Vector3fc from, Vector3fc to, float done) {
        return new Vector3f(from).lerp(to, done);
    }

    private static float uv(BakedQuad quad, float across, float along, boolean u) {
        return Mth.lerp(along, Mth.lerp(across, uv(quad, 0, u), uv(quad, 3, u)),
            Mth.lerp(across, uv(quad, 1, u), uv(quad, 2, u)));
    }

    private static float uv(BakedQuad quad, int vertex, boolean u) {
        return u ? UVPair.unpackU(quad.packedUV(vertex)) : UVPair.unpackV(quad.packedUV(vertex));
    }

    public void submit(PoseStack poseStack, SubmitNodeCollector collector) {
        collector.submitCustomGeometry(poseStack, quad.materialInfo().itemRenderType(), this::render);
    }

    private void render(PoseStack.Pose pose, VertexConsumer buffer) {
        for (int i = 0; i < PIECES; i++)
            for (int j = 0; j < PIECES; j++) {
                Corner a = corners[i][j], b = corners[i][j + 1], c = corners[i + 1][j + 1], d = corners[i + 1][j];
                Vector3f normal = new Vector3f(c.pos).sub(a.pos).cross(new Vector3f(d.pos).sub(b.pos));
                if (normal.lengthSquared() < 1e-12f)
                    continue;
                normal.normalize();
                for (Corner corner : new Corner[] {a, b, c, d}) {
                    Vector3f shaded = new Vector3f(normal).lerp(new Vector3f(0, 1, 0), corner.gloam).normalize();
                    buffer.addVertex(pose, corner.pos.x, corner.pos.y, corner.pos.z).setColor(corner.colour)
                        .setUv(corner.u, corner.v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(corner.light)
                        .setNormal(pose, shaded.x, shaded.y, shaded.z);
                }
            }
    }
}
