package io.github.soryyyn.elsewhere.client.drift;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/**
 * What a player sees from inside a Block of Unstable Matter: the world outside in the dark, gone in the distance, and specks that hang
 * still, so that they stream past. It fades in and out.
 */
public final class UnstableMatterView {
    /** How far one sees, in blocks. */
    private static final float SIGHT = 48;
    /** The dark over everything, the darkest of Unstable Matter's colours (palettes/unstable_matter.gpl). */
    private static final int DARK = 0x0F0C18;
    private static final float DARKNESS = 0.6F;
    private static final Identifier VEIL = CreateElsewhere.asResource("textures/misc/unstable_matter_veil.png");
    private static final float FADE_MILLIS = 250;
    /** The middle of Unstable Matter's dark ramp (palettes/unstable_matter.gpl). */
    private static final Vector4f COLOUR = new Vector4f(ARGB.vector3fFromRGB24(0x1B1433), 1);
    private static final int SPECKS_PER_TICK = 8, TRIES_PER_TICK = 40, SPECKS_RANGE = 6;

    private static float depth;
    private static long lastFrame;

    private UnstableMatterView() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(UnstableMatterView::tick);
    }

    /** Whether the fog hides everything far away, the sky too. */
    public static boolean hidesSky() {
        return depth >= 1;
    }

    /** Draws {@code fog} towards Unstable Matter's, once a frame. */
    public static void apply(FogData fog, Vec3 camera, float renderDistance) {
        Minecraft minecraft = Minecraft.getInstance();
        long now = Util.getMillis();
        float step = Math.min(1, (now - lastFrame) / FADE_MILLIS);
        lastFrame = now;
        depth = Mth.clamp(depth + (UnstableMatterDrift.isIn(minecraft.level, camera) ? step : -step), 0, 1);
        if (depth == 0)
            return;
        fog.color.lerp(COLOUR, depth);
        fog.environmentalStart = Mth.lerp(depth, Math.min(fog.environmentalStart, renderDistance), 0);
        fog.environmentalEnd = closer(fog.environmentalEnd, renderDistance);
        fog.skyEnd = closer(fog.skyEnd, renderDistance);
        fog.cloudEnd = closer(fog.cloudEnd, renderDistance);
    }

    /** Lays the dark over the whole view, but not over the HUD. */
    public static void darken(PoseStack poseStack, SubmitNodeCollector collector) {
        if (depth == 0)
            return;
        int colour = ARGB.color((int) (255 * DARKNESS * depth), DARK);
        collector.submitCustomGeometry(poseStack, RenderTypes.blockScreenEffect(VEIL), (pose, quad) -> {
            quad.addVertex(pose.pose(), -1, -1, -0.5F).setUv(0, 0).setColor(colour);
            quad.addVertex(pose.pose(), 1, -1, -0.5F).setUv(1, 0).setColor(colour);
            quad.addVertex(pose.pose(), 1, 1, -0.5F).setUv(1, 1).setColor(colour);
            quad.addVertex(pose.pose(), -1, 1, -0.5F).setUv(0, 1).setColor(colour);
        });
    }

    /** By the same factor each moment, so that it doesn't all happen at the end. */
    private static float closer(float end, float renderDistance) {
        float from = Mth.clamp(end, SIGHT, Math.max(SIGHT, renderDistance));
        return from * (float) Math.pow(SIGHT / from, depth);
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.isPaused())
            return;
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        if (!UnstableMatterDrift.isIn(minecraft.level, camera))
            return;
        RandomSource random = minecraft.level.getRandom();
        int specks = 0;
        for (int i = 0; i < TRIES_PER_TICK && specks < SPECKS_PER_TICK; i++) {
            Vec3 at = camera.add(spread(random), spread(random), spread(random));
            if (at.distanceToSqr(camera) < 0.5 || !UnstableMatterDrift.isIn(minecraft.level, at))
                continue;
            minecraft.level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_MOTE, at.x, at.y, at.z, 0, 0, 0);
            specks++;
        }
    }

    private static double spread(RandomSource random) {
        return (random.nextDouble() * 2 - 1) * SPECKS_RANGE;
    }
}
