package io.github.soryyyn.sticky.client.tracks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The coat of honey on honeyed track, as a texture: the track block's own model once more, a hair off its faces, with
 * honey in place of its textures. It follows whatever the block looks like, so it fits every track shape and other
 * tracks (other materials, other mods' tracks) without knowing them. Faces looking up get blobs of honey
 * ({@code textures/block/honey_coat.png}), faces to the side honey running over their top edge and dripping down
 * ({@code honey_coat_side.png}), faces looking down none. The textures are laid on straight from above or from the side,
 * one tile to a block, so they run on from one block to the next.
 */
public final class HoneyCoat {
    private static final Identifier TOP = Identifier.fromNamespaceAndPath("create_sticky", "block/honey_coat");
    private static final Identifier SIDE = Identifier.fromNamespaceAndPath("create_sticky", "block/honey_coat_side");
    /** How far the coat stands off the faces under it, so they don't flicker through. */
    private static final float LIFT = 0.003f;
    /** How far off a face a drip hangs. */
    private static final float DRIP_OUT = 0.03f;
    /** Only top edges higher than this drip: the rails, not the ties lying on the ground. */
    private static final float DRIP_ABOVE = 0.15f;
    /** Faces less covered by their own texture than this get no honey; {@link #opaque} looks at this many squared. */
    private static final float SOLID = 0.6f;
    private static final int SAMPLES = 8;
    private static final Map<BlockState, Coat> CACHE = new HashMap<>();
    private static TextureAtlasSprite cachedTop;

    private HoneyCoat() {
    }

    /** The coat of a track block: its faces, and the edges honey drips off (relative to the block's corner). */
    public record Coat(List<BlockStateModelPart> parts, List<Vec3[]> drips) {
        static final Coat NONE = new Coat(List.of(), List.of());

        /** A random spot along one of the drip edges, in the world. */
        public Vec3 drip(net.minecraft.core.BlockPos pos, RandomSource random) {
            Vec3[] edge = drips.get(random.nextInt(drips.size()));
            return edge[0].lerp(edge[1], random.nextDouble()).add(pos.getX(), pos.getY(), pos.getZ());
        }
    }

    /** The coat of this track block's model, made once for each block state (again after a resource reload). */
    public static Coat of(BlockState state) {
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        TextureAtlasSprite top = atlas.getSprite(TOP);
        if (top != cachedTop) {
            CACHE.clear();
            cachedTop = top;
        }
        return CACHE.computeIfAbsent(state, s -> build(s, top, atlas.getSprite(SIDE)));
    }

    private static Coat build(BlockState state, TextureAtlasSprite top, TextureAtlasSprite side) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42L), parts);
        List<BakedQuad> quads = new ArrayList<>();
        List<Vec3[]> drips = new ArrayList<>();
        Material.Baked particle = null;
        for (BlockStateModelPart part : parts) {
            particle = part.particleMaterial();
            for (Direction direction : Direction.values())
                for (BakedQuad quad : part.getQuads(direction))
                    coat(quad, top, side, quads, drips);
            for (BakedQuad quad : part.getQuads(null))
                coat(quad, top, side, quads, drips);
        }
        if (quads.isEmpty())
            return Coat.NONE;
        return new Coat(List.of(new Part(List.copyOf(quads), particle)), List.copyOf(drips));
    }

    /** Lays honey over one face of the model, cut into pieces that each fit one tile of the texture. */
    private static void coat(BakedQuad quad, TextureAtlasSprite top, TextureAtlasSprite side, List<BakedQuad> out,
        List<Vec3[]> drips) {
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
        if (normal.y < -0.5f || opaque(quad) < SOLID)
            return;
        float ax = Math.abs(normal.x);
        float ay = Math.abs(normal.y);
        float az = Math.abs(normal.z);
        boolean up = ay >= ax && ay >= az;
        float topY = Float.NEGATIVE_INFINITY;
        for (Vector3f corner : corners)
            topY = Math.max(topY, corner.y);
        // the corners as x, y, z, then where they fall on the texture laid over the face (in blocks)
        List<float[]> polygon = new ArrayList<>(4);
        for (Vector3f c : corners) {
            float u = up || az >= ax ? c.x : c.z;
            float v = up ? c.z : topY - c.y;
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
        TextureAtlasSprite sprite = up ? top : side;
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
        if (!up)
            drip(corners, normal, drips);
    }

    /**
     * How much of a face its own texture covers, 0 to 1. Mostly see-through faces (like Create's flat stand-in for the
     * ties, seen from far off) get no honey, or it would hang in the air between the ties.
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

    /** The face's top edge, if high enough to drip from, a little off the face. */
    private static void drip(Vector3f[] corners, Vector3f normal, List<Vec3[]> drips) {
        int first = 0;
        for (int i = 1; i < 4; i++)
            if (corners[i].y > corners[first].y)
                first = i;
        int second = first == 0 ? 1 : 0;
        for (int i = 0; i < 4; i++)
            if (i != first && corners[i].y > corners[second].y)
                second = i;
        if (Math.min(corners[first].y, corners[second].y) <= DRIP_ABOVE)
            return;
        Vector3f a = new Vector3f(corners[first]).add(new Vector3f(normal).mul(DRIP_OUT));
        Vector3f b = new Vector3f(corners[second]).add(new Vector3f(normal).mul(DRIP_OUT));
        drips.add(new Vec3[] {new Vec3(a.x, a.y, a.z), new Vec3(b.x, b.y, b.z)});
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

    /** The coat's faces, all handed out unculled. */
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
