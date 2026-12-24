package io.github.soryyyn.elsewhere.client.depths.dome;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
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

/** The bubbles of Void Domes, also those on contraptions: made of whole blocks, clear in the middle and bright at the rim, like soap. */
public final class DomeBubbleRenderer {
    private static final int COLOUR = 0x8BDCF7, RIM = 0xB48CFF;
    private static final float FAINT = 0.05f, BRIGHT = 0.3f;
    /** Off the faces of the blocks beside it, which would flicker through. */
    private static final float INSIDE = 0.01f;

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
        for (Domes.Dome dome : Domes.in(minecraft.level)) {
            Vec3 middle = dome.before().lerp(dome.middle(), partial).subtract(camera);
            float radius = (float) Mth.lerp(partial, dome.radiusBefore(), dome.radius());
            if (radius > 0.01f)
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(), UnstableMatterRenderTypes.BLOCKS_OF_LIGHT,
                    (pose, buffer) -> shell(pose, buffer, middle, radius, time, null));
        }
    }

    /** The bubble round {@code middle}, seen from the pose's origin, or along {@code sight} where there is no perspective, as in Ponder. */
    static void shell(PoseStack.Pose pose, VertexConsumer buffer, Vec3 middle, double radius, float time, @Nullable Vector3f sight) {
        int far = Domes.reach(radius, 0, 0);
        for (int u = -far; u <= far; u++)
            for (int v = -far; v <= far; v++) {
                int reach = Domes.reach(radius, u, v);
                if (reach < 0)
                    continue;
                for (Direction.Axis axis : Direction.Axis.VALUES)
                    for (int side = -1; side <= 1; side += 2)
                        for (int corner = 0; corner < 4; corner++) {
                            float a = corner == 1 || corner == 2 ? 1 : 0, b = corner / 2;
                            point(pose, buffer, middle, axis, (reach + 0.5f - INSIDE) * side, u - 0.5f + a, v - 0.5f + b, a, b, time, sight);
                        }
            }
    }

    private static void point(PoseStack.Pose pose, VertexConsumer buffer, Vec3 middle, Direction.Axis axis, float out, float u, float v,
        float a, float b, float time, @Nullable Vector3f sight) {
        float x = axis == Direction.Axis.X ? out : u, y = axis == Direction.Axis.Y ? out : axis == Direction.Axis.X ? u : v, z = axis == Direction.Axis.Z ? out : v;
        float far = Mth.sqrt(x * x + y * y + z * z), nx = x / far, ny = y / far, nz = z / far;
        x += (float) middle.x;
        y += (float) middle.y;
        z += (float) middle.z;
        float edge = 1 - (sight != null ? Math.abs(sight.x * nx + sight.y * ny + sight.z * nz)
            : Math.abs(x * nx + y * ny + z * nz) / Math.max(0.01f, Mth.sqrt(x * x + y * y + z * z)));
        float pitch = (float) Math.acos(Mth.clamp(ny, -1, 1)), yaw = (float) Mth.atan2(nz, nx);
        float film = 0.5f + 0.5f * Mth.sin(pitch * 8 - time + 1.6f * Mth.sin(yaw * 3 + time * 0.6f));
        float shimmer = 0.5f + 2.5f * film * film * film * film;
        buffer.addVertex(pose, x, y, z).setColor(ARGB.color(FAINT * shimmer + BRIGHT * edge * edge * edge, ARGB.srgbLerp(edge, COLOUR, RIM)))
            .setUv(a, b).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }
}
