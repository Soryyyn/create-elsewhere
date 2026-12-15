package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A package over a rift. On its way in it comes apart: a glowing edge winds up round it, and behind the edge its walls
 * break into small cubes of Gloam that stream off in a spiral, circle over the pool and are swallowed in its middle.
 * Arriving, the cubes spiral out of the middle and build it, from the bottom up.
 */
public final class RiftPackage {
    /** Of a hovering package, next to one lying in the world. */
    static final float SIZE = 0.72f;
    /** In ticks: until the first cube leaves, until the last does, and how long each one flies. */
    private static final float IN_START = 8, IN_SPREAD = 13, IN_FLIGHT = 15, OUT_SPREAD = 13, OUT_FLIGHT = 14;
    /** How long a cube glows in its place before it leaves and after it lands. */
    private static final float GLOW = 1.8f;
    public static final int IN_TICKS = 36, OUT_TICKS = 31;

    /** The edge of a cube, in pixels of the package. */
    private static final float CUBE = 2;
    /** The glowing edge winds round the package this many times. */
    private static final int WINDS = 4;
    /** How often a cube circles the middle. */
    private static final float TURNS = 1.25f;
    private static final int LIGHT = 0xFFA27CF2, EDGE = 0xFF52309E, CORE = 0xFFC9A9FF, INSIDE = 0xFF151026;
    private static final int[] VIOLETS = {0xFF3D2482, 0xFF52309E, 0xFF6A48C4, 0xFF45206E, 0xFF2B195B};
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};
    private static final int STREAK_EVERY = 10;
    private static final RenderType WHITE =
        RenderTypes.entityCutout(CreateElsewhere.asResource("textures/block/gloam_rift_ripple.png"));

    /**
     * Where a whole package is.
     *
     * @param pos    its middle, in pixels from the middle of the pool's block or the floor
     * @param turn   in degrees
     * @param width  1 is hovering
     * @param height 1 is hovering
     */
    public record Pose(Vec3 pos, float turn, float width, float height) {
    }

    /**
     * The pool a package goes through.
     *
     * @param height of its surface, in pixels
     * @param circle how far out the cubes circle, in pixels
     */
    public record Pool(float height, float circle) {
    }

    private record Face(Vector3f[] corners, float[] us, float[] vs, int colour, int light, Vector3f normal) {
    }

    /** A cube's flight at one moment, {@code gone} from 0 in the package to 1 in the middle of the pool. */
    private record Flight(Vector3f pos, float turned, float size, float stretch, Vector3f along) {
    }

    private final Map<RenderType, List<Face>> faces = new IdentityHashMap<>();
    private final Vec3 middle;
    private final int light;

    private RiftPackage(Vec3 middle, int light) {
        this.middle = middle;
        this.light = light;
    }

    /** @param middle where the poses are measured from, in blocks */
    public static RiftPackage whole(ItemStack stack, Pose pose, Vec3 middle, int light) {
        RiftPackage drawn = new RiftPackage(middle, light);
        for (BakedQuad quad : quads(stack))
            drawn.addWhole(quad, PackageItem.getHeight(stack), pose);
        return drawn;
    }

    /**
     * A package on its way in or out.
     *
     * @param now    the ticks since it set off
     * @param poseAt where the package is so many ticks after it set off
     */
    public static RiftPackage passing(ItemStack stack, boolean in, float now, Function<Float, Pose> poseAt, Pool pool,
        Vec3 middle, int light) {
        RiftPackage drawn = new RiftPackage(middle, light);
        RandomSource random = RandomSource.create(stack.getItem().hashCode());
        for (BakedQuad quad : quads(stack))
            drawn.addCubes(quad, PackageItem.getHeight(stack), in, now, poseAt, pool, random);
        return drawn;
    }

    private static List<BakedQuad> quads(ItemStack stack) {
        PartialModel model = AllPartialModels.PACKAGES.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        List<BakedQuad> quads = new ArrayList<>();
        if (model == null)
            return quads;
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.get().collectParts(RandomSource.create(0), parts);
        for (BlockStateModelPart part : parts) {
            quads.addAll(part.getQuads(null));
            for (Direction side : Direction.values())
                quads.addAll(part.getQuads(side));
        }
        return quads;
    }

    private void addWhole(BakedQuad quad, float tall, Pose pose) {
        Vector3f[] corners = corners(quad);
        Vector3f normal = normal(corners);
        for (Vector3f corner : corners)
            turn(corner.sub(0.5f, tall / 2, 0.5f).mul(scale(pose)), pose.turn).add(blocks(pose.pos));
        add(quad.materialInfo().itemRenderType(), corners, us(quad, 0, 1, 0, 1), vs(quad, 0, 1, 0, 1), -1, light,
            turn(normal, pose.turn));
    }

    private void addCubes(BakedQuad quad, float tall, boolean in, float now, Function<Float, Pose> poseAt, Pool pool,
        RandomSource random) {
        Vector3f[] wall = corners(quad);
        Vector3f across = new Vector3f(wall[3]).sub(wall[0]), along = new Vector3f(wall[1]).sub(wall[0]);
        Vector3f normal = normal(wall);
        int wide = Math.max(1, Math.round(across.length() * 16 / CUBE));
        int high = Math.max(1, Math.round(along.length() * 16 / CUBE));
        Vector3f a = new Vector3f(across).div(wide * 2), b = new Vector3f(along).div(high * 2);
        Vector3f deep = new Vector3f(normal).mul(CUBE / 32);
        for (int i = 0; i < wide; i++)
            for (int j = 0; j < high; j++) {
                Vector3f at = new Vector3f(wall[0]).add(new Vector3f(a).mul(2 * i + 1)).add(new Vector3f(b).mul(2 * j + 1))
                    .sub(deep).sub(0.5f, tall / 2, 0.5f);
                float order = order(at, tall, random.nextFloat());
                int colour = random.nextInt(STREAK_EVERY) == 0 ? STREAKS[random.nextInt(STREAKS.length)]
                    : VIOLETS[random.nextInt(VIOLETS.length)];
                Vector3f axis = new Vector3f(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f);
                float circle = pool.circle * (0.75f + 0.5f * random.nextFloat()), lift = random.nextFloat() * 2;
                float small = 0.2f + 0.35f * random.nextFloat();

                float leavesOrLandsAt = in ? IN_START + order * IN_SPREAD : order * OUT_SPREAD + OUT_FLIGHT;
                float ticksInFlight = in ? now - leavesOrLandsAt : leavesOrLandsAt - now;
                float gone = ticksInFlight / (in ? IN_FLIGHT : OUT_FLIGHT);
                if (gone >= 1)
                    continue;
                Pose pose = poseAt.apply(ticksInFlight > 0 ? leavesOrLandsAt : now);
                Vector3f scale = scale(pose);
                Vector3f pos = turn(new Vector3f(at).mul(scale), pose.turn).add(blocks(pose.pos));
                Vector3f[] edges = {turn(new Vector3f(a).mul(scale), pose.turn), turn(new Vector3f(b).mul(scale), pose.turn),
                    turn(new Vector3f(deep).mul(scale), pose.turn)};
                if (ticksInFlight > 0) {
                    Flight flight = fly(pos, gone, in, pool.height + lift * 0.5f, circle, small);
                    pos = flight.pos;
                    for (Vector3f edge : edges) {
                        edge.rotate(new Quaternionf().rotateAxis(gone * gone * 5, axis.normalize(new Vector3f())))
                            .rotateY(-flight.turned).mul(flight.size);
                        edge.add(new Vector3f(flight.along).mul(edge.dot(flight.along) * (flight.stretch - 1)));
                    }
                }
                float[] us = us(quad, i / (float) wide, (i + 1f) / wide, j / (float) high, (j + 1f) / high);
                float[] vs = vs(quad, i / (float) wide, (i + 1f) / wide, j / (float) high, (j + 1f) / high);
                boolean glows = ticksInFlight > -GLOW;
                addCube(pos, edges, glows ? glow(ticksInFlight, gone, colour) : INSIDE, glows ? null : quad, us, vs);
            }
    }

    /** When a cube leaves or lands, 0 to 1: one after the other along a line that winds up round the package. */
    private static float order(Vector3f at, float tall, float random) {
        float round = Mth.frac((float) (Math.atan2(at.z, at.x) / Mth.TWO_PI));
        float up = Mth.clamp(at.y / tall + 0.5f, 0, 1) * WINDS;
        return Mth.clamp((Mth.floor(Math.min(up, WINDS - 0.01f)) + round) / WINDS + (random - 0.5f) * 0.2f, 0, 1);
    }

    private static Flight fly(Vector3f from, float gone, boolean in, float low, float circle, float small) {
        float far = Mth.sqrt(from.x * from.x + from.z * from.z) * 16;
        float out = Mth.lerp(Mth.smoothstep(Math.min(1, gone / 0.45f)), far, circle) * (1 - (float) Math.pow(gone, 2.4));
        float turned = TURNS * Mth.TWO_PI * (0.3f * gone + 0.7f * (float) Math.pow(gone, 2.2));
        if (!in)
            turned = -turned;
        double angle = Math.atan2(from.z, from.x) + turned;
        float height = Mth.lerp(Mth.smoothstep(Math.min(1, gone / 0.7f)), from.y * 16, low + 0.8f);
        height -= 2.5f * Mth.smoothstep(Math.max(0, gone - 0.8f) / 0.2f);
        Vector3f along = new Vector3f((float) -Math.sin(angle), 0, (float) Math.cos(angle));
        return new Flight(new Vector3f((float) Math.cos(angle) * out, height, (float) Math.sin(angle) * out).div(16),
            turned, Mth.lerp(Mth.smoothstep(gone), 1, small), 1 + 4.5f * gone * gone, along);
    }

    /** It flares up as the edge passes it, cools to its own colour, and glows again close to the middle of the pool. */
    private static int glow(float ticksInFlight, float gone, int colour) {
        if (ticksInFlight < 0)
            return ARGB.srgbLerp(1 + ticksInFlight / GLOW, EDGE, LIGHT);
        int cooled = ARGB.srgbLerp(Math.min(1, gone * 7), LIGHT, colour);
        return ARGB.srgbLerp(0.9f * Mth.smoothstep(Mth.clamp((gone - 0.55f) / 0.35f, 0, 1)), cooled, CORE);
    }

    /** @param outside the wall it still wears on its outer side, or null */
    private void addCube(Vector3f pos, Vector3f[] edges, int colour, BakedQuad outside, float[] us, float[] vs) {
        Vector3f[] front = new Vector3f[4], back = new Vector3f[4];
        for (int n = 0; n < 4; n++) {
            Vector3f off = new Vector3f(edges[0]).mul(n < 2 ? -1 : 1).add(new Vector3f(edges[1]).mul(n == 0 || n == 3 ? -1 : 1));
            front[n] = new Vector3f(pos).add(off).add(edges[2]);
            // narrower at the back: the sides of two walls' cubes would lie in each other at the package's edges
            back[n] = new Vector3f(pos).add(off.mul(0.75f)).sub(edges[2]);
        }
        if (outside != null)
            add(outside.materialInfo().itemRenderType(), front, us, vs, -1, light, normal(front));
        else
            addPlain(colour, front);
        for (int n = 0; n < 4; n++) {
            int next = (n + 1) % 4;
            addPlain(colour, front[next], front[n], back[n], back[next]);
        }
        addPlain(colour, back[3], back[2], back[1], back[0]);
    }

    /** As bright as the pool, with sides a little darker, so that it looks solid. */
    private void addPlain(int colour, Vector3f... corners) {
        Vector3f normal = normal(corners);
        float shade = 0.8f + 0.2f * normal.y - 0.08f * Math.abs(normal.x);
        add(WHITE, corners, new float[] {0.1f, 0.1f, 0.9f, 0.9f}, new float[] {0.1f, 0.9f, 0.9f, 0.1f},
            ARGB.scaleRGB(colour, shade), LightCoordsUtil.FULL_BRIGHT, new Vector3f(0, 1, 0));
    }

    private void add(RenderType type, Vector3f[] corners, float[] us, float[] vs, int colour, int light, Vector3f normal) {
        faces.computeIfAbsent(type, key -> new ArrayList<>()).add(new Face(corners, us, vs, colour, light, normal));
    }

    private static Vector3f scale(Pose pose) {
        return new Vector3f(SIZE * pose.width, SIZE * pose.height, SIZE * pose.width);
    }

    private static Vector3f turn(Vector3f at, float degrees) {
        return at.rotateY(degrees * Mth.DEG_TO_RAD);
    }

    private static Vector3f blocks(Vec3 pixels) {
        return pixels.scale(1 / 16.0).toVector3f();
    }

    private static Vector3f[] corners(BakedQuad quad) {
        return new Vector3f[] {new Vector3f(quad.position0()), new Vector3f(quad.position1()),
            new Vector3f(quad.position2()), new Vector3f(quad.position3())};
    }

    private static Vector3f normal(Vector3f[] corners) {
        Vector3f normal = new Vector3f(corners[2]).sub(corners[0]).cross(new Vector3f(corners[3]).sub(corners[1]));
        return normal.lengthSquared() < 1e-14f ? new Vector3f(0, 1, 0) : normal.normalize();
    }

    /** The texture's u at the corners of the piece from across0 to across1 and from along0 to along1. */
    private static float[] us(BakedQuad quad, float across0, float across1, float along0, float along1) {
        return new float[] {uv(quad, across0, along0, true), uv(quad, across0, along1, true),
            uv(quad, across1, along1, true), uv(quad, across1, along0, true)};
    }

    private static float[] vs(BakedQuad quad, float across0, float across1, float along0, float along1) {
        return new float[] {uv(quad, across0, along0, false), uv(quad, across0, along1, false),
            uv(quad, across1, along1, false), uv(quad, across1, along0, false)};
    }

    private static float uv(BakedQuad quad, float across, float along, boolean u) {
        return Mth.lerp(along, Mth.lerp(across, uv(quad, 0, u), uv(quad, 3, u)),
            Mth.lerp(across, uv(quad, 1, u), uv(quad, 2, u)));
    }

    private static float uv(BakedQuad quad, int vertex, boolean u) {
        return u ? UVPair.unpackU(quad.packedUV(vertex)) : UVPair.unpackV(quad.packedUV(vertex));
    }

    public void submit(PoseStack poseStack, SubmitNodeCollector collector) {
        faces.forEach((type, of) -> collector.submitCustomGeometry(poseStack, type,
            (pose, buffer) -> of.forEach(face -> draw(face, pose, buffer))));
    }

    private void draw(Face face, PoseStack.Pose pose, VertexConsumer buffer) {
        for (int n = 0; n < 4; n++)
            buffer.addVertex(pose, face.corners[n].x + (float) middle.x, face.corners[n].y + (float) middle.y,
                face.corners[n].z + (float) middle.z).setColor(face.colour).setUv(face.us[n], face.vs[n])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(face.light)
                .setNormal(pose, face.normal.x, face.normal.y, face.normal.z);
    }
}
