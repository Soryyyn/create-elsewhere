package io.github.soryyyn.elsewhere.client.depths.dome;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.dome.Domes.Dome;
import java.util.List;
import java.util.stream.DoubleStream;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The bubbles of Void Domes, also those on contraptions: made of whole blocks, clear in the middle and bright at the rim, like soap.
 * Those that meet are one: no walls inside, and one skin.
 */
public final class DomeBubbleRenderer {
    private static final int COLOUR = 0x8BDCF7, RIM = 0xB48CFF;
    private static final float FAINT = 0.05f, BRIGHT = 0.3f;
    /** Off the faces of the blocks beside it, which would flicker through. */
    private static final float INSIDE = 0.01f;
    /** How many blocks round the place where two meet the skin of one runs over into that of the other. */
    private static final float BLENDS = 3;

    private DomeBubbleRenderer() {
    }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(DomeBubbleRenderer::draw);
    }

    private static void draw(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return;
        float partial = context.levelState().worldPartialTicks;
        float time = (minecraft.level.getGameTime() % 24000 + partial) * 0.05f;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        List<Dome> domes = Domes.in(minecraft.level).stream().map(dome -> dome.from(camera, partial)).filter(dome -> dome.radius() > 0.01).toList();
        for (Dome dome : domes) {
            Shell shell = new Shell(dome, domes.stream().filter(dome::meets).toList(), time, null);
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), UnstableMatterRenderTypes.BLOCKS_OF_LIGHT, shell::draw);
        }
    }

    /**
     * What is seen of the bubble of {@code dome} among those it meets, itself too, from the pose's origin, or along {@code sight}
     * where there is no perspective, as in Ponder.
     */
    public record Shell(Dome dome, List<Dome> joined, float time, @Nullable Vector3f sight) {
        public void draw(PoseStack.Pose pose, VertexConsumer buffer) {
            double[][] cuts = new double[][] {cuts(Direction.Axis.X), cuts(Direction.Axis.Y), cuts(Direction.Axis.Z)};
            int far = Domes.reach(dome.radius(), 0, 0);
            for (int u = -far; u <= far; u++)
                for (int v = -far; v <= far; v++) {
                    int reach = Domes.reach(dome.radius(), u, v);
                    if (reach < 0)
                        continue;
                    for (Direction.Axis axis : Direction.Axis.VALUES)
                        for (int side = -1; side <= 1; side += 2)
                            wall(pose, buffer, axis, (reach + 0.5f) * side, side, u - 0.5f, v - 0.5f, cuts);
                }
        }

        /** Where the blocks of the others divide those of this one, which only one that moves does, from 0 to 1. */
        private double[] cuts(Direction.Axis axis) {
            return DoubleStream.concat(DoubleStream.of(0, 1), joined.stream().mapToDouble(other -> Mth.frac(other.middle().get(axis) - dome.middle().get(axis)))
                .filter(cut -> cut > 0.001 && cut < 0.999)).sorted().distinct().toArray();
        }

        private void wall(PoseStack.Pose pose, VertexConsumer buffer, Direction.Axis axis, float out, int side, float u, float v, double[][] cuts) {
            if (!nearAnother(place(axis, out, u + 0.5f, v + 0.5f))) {
                part(pose, buffer, axis, out - INSIDE * side, u, v, 0, 0, 1, 1);
                return;
            }
            double[] across = cuts[axis == Direction.Axis.X ? 1 : 0], along = cuts[axis == Direction.Axis.Z ? 1 : 2];
            for (int i = 1; i < across.length; i++)
                for (int j = 1; j < along.length; j++) {
                    float a = (float) across[i - 1], b = (float) along[j - 1], toA = (float) across[i], toB = (float) along[j];
                    float midU = u + (a + toA) / 2, midV = v + (b + toB) / 2;
                    if (isOutside(place(axis, out + INSIDE * side, midU, midV), place(axis, out - INSIDE * side, midU, midV)))
                        part(pose, buffer, axis, out - INSIDE * side, u, v, a, b, toA, toB);
                }
        }

        private boolean nearAnother(Vec3 at) {
            for (Dome other : joined)
                if (other != dome && at.distanceTo(other.middle()) < other.radius() + BLENDS + 1)
                    return true;
            return false;
        }

        /** Whether the wall between two places is one of the whole bubble. Where two have the same wall, the first one draws it. */
        private boolean isOutside(Vec3 over, Vec3 under) {
            boolean drawn = false, before = true;
            for (Dome other : joined) {
                if (other == dome)
                    before = false;
                else if (other.holds(over.x, over.y, over.z))
                    return false;
                else
                    drawn |= before && other.holds(under.x, under.y, under.z);
            }
            return !drawn;
        }

        private Vec3 place(Direction.Axis axis, float out, float u, float v) {
            float x = axis == Direction.Axis.X ? out : u, y = axis == Direction.Axis.Y ? out : axis == Direction.Axis.X ? u : v, z = axis == Direction.Axis.Z ? out : v;
            return dome.middle().add(x, y, z);
        }

        private void part(PoseStack.Pose pose, VertexConsumer buffer, Direction.Axis axis, float out, float u, float v, float a, float b, float toA, float toB) {
            point(pose, buffer, place(axis, out, u + a, v + b), a, b);
            point(pose, buffer, place(axis, out, u + toA, v + b), toA, b);
            point(pose, buffer, place(axis, out, u + toA, v + toB), toA, toB);
            point(pose, buffer, place(axis, out, u + a, v + toB), a, toB);
        }

        private void point(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, float a, float b) {
            float x = (float) at.x, y = (float) at.y, z = (float) at.z, nx = 0, ny = 0, nz = 0, waves = 0, all = 0;
            for (Dome other : joined) {
                float dx = (float) (at.x - other.middle().x), dy = (float) (at.y - other.middle().y), dz = (float) (at.z - other.middle().z);
                float far = Mth.sqrt(dx * dx + dy * dy + dz * dz), counts = 1 - Math.max(0, far - (float) other.radius()) / BLENDS;
                if (counts <= 0)
                    continue;
                counts *= counts;
                nx += counts * dx / far;
                ny += counts * dy / far;
                nz += counts * dz / far;
                waves += counts * film(dx / far, dy / far, dz / far);
                all += counts;
            }
            float length = Math.max(0.01f, Mth.sqrt(nx * nx + ny * ny + nz * nz));
            nx /= length;
            ny /= length;
            nz /= length;
            float edge = 1 - (sight != null ? Math.abs(sight.x * nx + sight.y * ny + sight.z * nz)
                : Math.abs(x * nx + y * ny + z * nz) / Math.max(0.01f, Mth.sqrt(x * x + y * y + z * z)));
            float film = waves / all, shimmer = 0.5f + 2.5f * film * film * film * film;
            buffer.addVertex(pose, x, y, z).setColor(ARGB.color(FAINT * shimmer + BRIGHT * edge * edge * edge, ARGB.srgbLerp(edge, COLOUR, RIM)))
                .setUv(a, b).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        }

        private float film(float nx, float ny, float nz) {
            float pitch = (float) Math.acos(Mth.clamp(ny, -1, 1)), yaw = (float) Mth.atan2(nz, nx);
            return 0.5f + 0.5f * Mth.sin(pitch * 8 - time + 1.6f * Mth.sin(yaw * 3 + time * 0.6f));
        }
    }
}
