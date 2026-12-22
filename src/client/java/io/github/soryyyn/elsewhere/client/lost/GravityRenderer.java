package io.github.soryyyn.elsewhere.client.lost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.lost.Gravity;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Streaks of light in front of a Gravity Inverter that run the way things fall there, as fast as they fall. */
public final class GravityRenderer {
    private static final int UP = 0x8BDCF7, HEAVY = 0xF8B070;
    private static final float PER_BLOCK = 0.22f, WIDE = 0.035f;

    private GravityRenderer() {
    }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(GravityRenderer::draw);
    }

    private static void draw(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return;
        float time = minecraft.level.getGameTime() % 72000 + context.levelState().worldPartialTicks;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        for (Gravity.Field field : Gravity.in(minecraft.level))
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), UnstableMatterRenderTypes.LIGHT,
                (pose, buffer) -> streaks(pose, buffer, field, camera, time));
    }

    private static void streaks(PoseStack.Pose pose, VertexConsumer buffer, Gravity.Field field, Vec3 camera, float time) {
        AABB box = field.box();
        float high = (float) box.getYsize(), weight = (float) field.weight();
        float length = Mth.clamp(Math.abs(weight) * 0.9f, 0.07f, 2.2f);
        RandomSource random = RandomSource.create(Double.hashCode(box.minX * 31 + box.minY * 17 + box.minZ));
        int count = (int) (box.getXsize() * box.getYsize() * box.getZsize() * PER_BLOCK);
        for (int i = 0; i < count; i++) {
            float x = (float) (Mth.lerp(random.nextFloat(), box.minX, box.maxX) - camera.x), z = (float) (Mth.lerp(random.nextFloat(), box.minZ, box.maxZ) - camera.z);
            float speed = (0.6f + 0.8f * random.nextFloat()) * Mth.clamp(weight * -0.09f, -0.3f, 0.3f);
            float at = Mth.positiveModulo(random.nextFloat() * high + time * speed, high);
            float strong = (0.25f + 0.5f * random.nextFloat()) * Mth.clamp(Math.min(at, high - at) / 1.5f, 0, 1);
            streak(pose, buffer, x, (float) (box.minY + at - camera.y), z, length, ARGB.color(strong, weight > 1 ? HEAVY : UP));
        }
    }

    /** Turned to the eye about its length, and fading out at its ends. */
    private static void streak(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float length, int colour) {
        float far = Math.max(0.01f, Mth.sqrt(x * x + z * z)), wx = -z / far * WIDE, wz = x / far * WIDE;
        for (int end = -1; end <= 1; end += 2) {
            corner(pose, buffer, x - wx, y, z - wz, 0, colour);
            corner(pose, buffer, x + wx, y, z + wz, 0, colour);
            corner(pose, buffer, x + wx, y + end * length / 2, z + wz, 1, colour);
            corner(pose, buffer, x - wx, y + end * length / 2, z - wz, 1, colour);
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float out, int colour) {
        buffer.addVertex(pose, x, y, z).setColor(colour).setUv(0, out).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
            .setNormal(pose, 0, 1, 0);
    }
}
