package io.github.soryyyn.sticky.client.tracks;

import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackShape;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The honey on honeyed track, as a thin film over its rails: the faces of the track block's own model that belong to
 * the rails, once more, a hair off them, with {@code textures/block/honey_coat.png} in place of their texture. It
 * follows whatever the block looks like, so it fits every track shape and other tracks (other materials, other mods'
 * tracks) without knowing their models.
 *
 * <p>A face is part of a rail if it reaches higher over the track bed than the ties do: measured in the frame of each
 * way through the block (two on a crossing), tilted with a slope. The texture is laid on straight from above (faces
 * looking up) or from the side, one tile to a block, shifted by a few quarter tiles that depend on the block's
 * position so its thicker drops don't repeat. Faces looking down, and faces their own texture leaves mostly
 * see-through, get none.
 */
public final class HoneyCoat {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("create_sticky", "block/honey_coat");
    /** How far the film stands off the faces under it, so they don't flicker through. */
    private static final float LIFT = 0.002f;
    /** Rails reach higher than this over the track bed, ties don't (Create's: ties 0.13, rails 0.34; on a slope 0.07 and 0.28). */
    private static final float RAIL_FLAT = 0.2f;
    private static final float RAIL_SLOPE = 0.15f;
    /** Faces less covered by their own texture than this get no honey; {@link #opaque} looks at this many squared. */
    private static final float SOLID = 0.6f;
    private static final int SAMPLES = 8;
    /** Each block shifts the texture by its own quarter tiles, so the drops don't repeat block after block. */
    private static final int VARIANTS = 16;
    private static final Map<Key, List<BlockStateModelPart>> CACHE = new HashMap<>();
    private static TextureAtlasSprite cachedSprite;

    private HoneyCoat() {
    }

    private record Key(BlockState state, int variant) {
    }

    /** The film for a track block, made once for each block state and shift (again after a resource reload). */
    public static List<BlockStateModelPart> of(BlockState state, BlockPos pos) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
            .getSprite(TEXTURE);
        if (sprite != cachedSprite) {
            CACHE.clear();
            cachedSprite = sprite;
        }
        int variant = (int) Math.floorMod(Mth.getSeed(pos) >> 16, VARIANTS);
        return CACHE.computeIfAbsent(new Key(state, variant), key -> build(key.state(), sprite, (variant & 3) / 4f,
            (variant >> 2) / 4f));
    }

    private static List<BlockStateModelPart> build(BlockState state, TextureAtlasSprite sprite, float shiftU,
        float shiftV) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42L), parts);
        List<Bed> beds = beds(state);
        List<BakedQuad> quads = new ArrayList<>();
        Material.Baked particle = null;
        for (BlockStateModelPart part : parts) {
            particle = part.particleMaterial();
            for (Direction direction : Direction.values())
                for (BakedQuad quad : part.getQuads(direction))
                    coat(quad, sprite, beds, shiftU, shiftV, quads);
            for (BakedQuad quad : part.getQuads(null))
                coat(quad, sprite, beds, shiftU, shiftV, quads);
        }
        return quads.isEmpty() ? List.of() : List.of(new Part(List.copyOf(quads), particle));
    }

    /** A way through the block: from the block's corner into a frame with y square to the track bed. */
    private record Bed(Matrix4f toBed, float rail) {
    }

    /** The beds of the ways through a track block; a flat one if it has no track shape. */
    private static List<Bed> beds(BlockState state) {
        List<Bed> beds = new ArrayList<>();
        if (state.hasProperty(TrackBlock.SHAPE) && state.getValue(TrackBlock.SHAPE) != TrackShape.NONE)
            for (Vec3 axis : state.getValue(TrackBlock.SHAPE).getAxes()) {
                double flat = Math.sqrt(axis.x * axis.x + axis.z * axis.z);
                if (flat < 1.0E-4)
                    continue;
                boolean slope = Math.abs(axis.y) > 1.0E-4;
                Matrix4f frame = new Matrix4f().translate(0.5f, slope ? 0.5f : 0f, 0.5f)
                    .rotateY((float) Math.atan2(axis.x, axis.z))
                    .rotateX((float) -Math.atan2(axis.y, flat));
                beds.add(new Bed(frame.invert(), slope ? RAIL_SLOPE : RAIL_FLAT));
            }
        if (beds.isEmpty())
            beds.add(new Bed(new Matrix4f(), RAIL_FLAT));
        return beds;
    }

    private static boolean onRail(Vector3f[] corners, List<Bed> beds) {
        for (Bed bed : beds)
            for (Vector3f corner : corners)
                if (bed.toBed().transformPosition(corner, new Vector3f()).y > bed.rail())
                    return true;
        return false;
    }

    /** Lays honey over one face of a rail, cut into pieces that each fit one tile of the texture. */
    private static void coat(BakedQuad quad, TextureAtlasSprite sprite, List<Bed> beds, float shiftU, float shiftV,
        List<BakedQuad> out) {
        Vector3f[] corners = new Vector3f[4];
        for (int i = 0; i < 4; i++)
            corners[i] = new Vector3f(quad.position(i));
        Vector3f normal = new Vector3f(corners[2]).sub(corners[0]).cross(new Vector3f(corners[3]).sub(corners[1]));
        if (normal.lengthSquared() < 1.0E-10f)
            return;
        normal.normalize();
        Vec3i facing = quad.direction().getUnitVec3i();
        if (normal.x * facing.getX() + normal.y * facing.getY() + normal.z * facing.getZ() < 0)
            normal.negate();
        if (normal.y < -0.5f || !onRail(corners, beds) || opaque(quad) < SOLID)
            return;
        float ax = Math.abs(normal.x);
        float ay = Math.abs(normal.y);
        float az = Math.abs(normal.z);
        boolean up = ay >= ax && ay >= az;
        // the corners as x, y, z, then where they fall on the texture laid over the face (in blocks)
        List<float[]> polygon = new ArrayList<>(4);
        for (Vector3f c : corners) {
            float u = (up || az >= ax ? c.x : c.z) + shiftU;
            float v = (up ? c.z : -c.y) + shiftV;
            polygon.add(new float[] {c.x + normal.x * LIFT, c.y + normal.y * LIFT, c.z + normal.z * LIFT, u, v});
        }
        float minU = Float.POSITIVE_INFINITY, maxU = Float.NEGATIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY, maxV = Float.NEGATIVE_INFINITY;
        for (float[] c : polygon) {
            minU = Math.min(minU, c[3]);
            maxU = Math.max(maxU, c[3]);
            minV = Math.min(minV, c[4]);
            maxV = Math.max(maxV, c[4]);
        }
        BakedQuad.MaterialInfo from = quad.materialInfo();
        BakedQuad.MaterialInfo info = new BakedQuad.MaterialInfo(sprite, ChunkSectionLayer.TRANSLUCENT,
            from.itemRenderType(), from.itemGlintRenderType(), from.itemGlintSpecialRenderType(), -1,
            from.shadeDirectionOverride(), 0);
        for (int cu = (int) Math.floor(minU + 1.0E-4f); cu < (int) Math.ceil(maxU - 1.0E-4f); cu++)
            for (int cv = (int) Math.floor(minV + 1.0E-4f); cv < (int) Math.ceil(maxV - 1.0E-4f); cv++) {
                List<float[]> piece = clip(clip(clip(clip(polygon, 3, cu, true), 3, cu + 1, false), 4, cv, true), 4,
                    cv + 1, false);
                if (piece.size() >= 3)
                    emit(piece, cu, cv, sprite, quad.direction(), info, out);
            }
    }

    /**
     * How much of a face its own texture covers, 0 to 1. Mostly see-through faces (like Create's flat stand-in for the
     * ties, seen from far off) get no honey, or it would hang in the air.
     */
    private static float opaque(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.materialInfo().sprite();
        float spanU = sprite.getU1() - sprite.getU0();
        float spanV = sprite.getV1() - sprite.getV0();
        if (spanU <= 0 || spanV <= 0)
            return 1;
        int width = sprite.contents().width();
        int height = sprite.contents().height();
        int solid = 0;
        for (int i = 0; i < SAMPLES; i++)
            for (int j = 0; j < SAMPLES; j++) {
                float s = (i + 0.5f) / SAMPLES;
                float t = (j + 0.5f) / SAMPLES;
                float u = lerp(t, lerp(s, u(quad, 0), u(quad, 1)), lerp(s, u(quad, 3), u(quad, 2)));
                float v = lerp(t, lerp(s, v(quad, 0), v(quad, 1)), lerp(s, v(quad, 3), v(quad, 2)));
                int x = Math.clamp((int) ((u - sprite.getU0()) / spanU * width), 0, width - 1);
                int y = Math.clamp((int) ((v - sprite.getV0()) / spanV * height), 0, height - 1);
                if (!sprite.contents().isTransparent(0, x, y))
                    solid++;
            }
        return solid / (float) (SAMPLES * SAMPLES);
    }

    private static float u(BakedQuad quad, int corner) {
        return UVPair.unpackU(quad.packedUV(corner));
    }

    private static float v(BakedQuad quad, int corner) {
        return UVPair.unpackV(quad.packedUV(corner));
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    /** The part of the polygon on one side of the line where its value at {@code index} is {@code value}. */
    private static List<float[]> clip(List<float[]> polygon, int index, float value, boolean above) {
        List<float[]> out = new ArrayList<>(polygon.size() + 2);
        for (int i = 0; i < polygon.size(); i++) {
            float[] a = polygon.get(i);
            float[] b = polygon.get((i + 1) % polygon.size());
            float da = above ? a[index] - value : value - a[index];
            float db = above ? b[index] - value : value - b[index];
            if (da >= 0)
                out.add(a);
            if ((da >= 0) != (db >= 0)) {
                float t = da / (da - db);
                float[] cut = new float[5];
                for (int k = 0; k < 5; k++)
                    cut[k] = a[k] + (b[k] - a[k]) * t;
                out.add(cut);
            }
        }
        return out;
    }

    /** A polygon as quads fanning out from its first corner; a triangle repeats its last corner. */
    private static void emit(List<float[]> piece, int cu, int cv, TextureAtlasSprite sprite, Direction direction,
        BakedQuad.MaterialInfo info, List<BakedQuad> out) {
        for (int i = 1; i + 1 < piece.size(); i += 2) {
            float[] a = piece.get(0);
            float[] b = piece.get(i);
            float[] c = piece.get(i + 1);
            float[] d = piece.get(Math.min(i + 2, piece.size() - 1));
            out.add(new BakedQuad(position(a), position(b), position(c), position(d), uv(a, cu, cv, sprite),
                uv(b, cu, cv, sprite), uv(c, cu, cv, sprite), uv(d, cu, cv, sprite), direction, info));
        }
    }

    private static Vector3f position(float[] corner) {
        return new Vector3f(corner[0], corner[1], corner[2]);
    }

    private static long uv(float[] corner, int cu, int cv, TextureAtlasSprite sprite) {
        float u = Math.clamp(corner[3] - cu, 0f, 1f);
        float v = Math.clamp(corner[4] - cv, 0f, 1f);
        return UVPair.pack(sprite.getU(u), sprite.getV(v));
    }

    /** The film's faces, all handed out unculled. */
    private record Part(List<BakedQuad> quads, Material.Baked particle) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return direction == null ? quads : List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        public int materialFlags() {
            return BakedQuad.FLAG_TRANSLUCENT;
        }
    }
}
