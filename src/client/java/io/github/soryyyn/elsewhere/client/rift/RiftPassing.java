package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.elsewhere.client.rift.RiftPackage.Pose;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A package on its way through a rift. Going in it soaks up Gloam until it is as dark as the pool, then the pool rises
 * round it, closes over it and takes it down. Coming out it is pushed up dark under a hill of Gloam that opens and runs
 * off to the rim, and then the Gloam drains from it.
 */
public final class RiftPassing {
    public static final int IN_TICKS = 36, OUT_TICKS = 31;
    /** The tick of the way in that the pool is closed over the package. */
    static final int CLOSED_TICK = 27;
    /** How far under the surface a package is out of sight, in pixels, and how small it is there. */
    private static final float UNDER = 6, SMALL = 0.75f;
    /** Round a package, in pixels. */
    private static final float CLOSE = 7.5f;
    /** How high the ring and the closed hill are, and how thick, in pixels. */
    private static final float WAVE = 15, HILL = 8, RING_THICK = 3.6f, HILL_THICK = 8;
    /** In radians a tick, the way the pool turns. */
    private static final float TURNING = 0.16f;
    private static final int GLOW = 0x6A30F0;
    private static final float HALO = 12;

    /**
     * The pool a package goes through.
     *
     * @param height of its surface, in pixels
     * @param radius in pixels
     */
    public record Pool(float height, float radius) {
    }

    private final RiftPackage box;
    private final RiftWave wave;
    private final boolean isOver;
    private final Pool pool;
    private final Vector3f middle;
    private final float glow;

    /**
     * @param now    the ticks since it set off
     * @param pose   where the package is if it isn't under the surface
     * @param middle where the pose is measured from, in blocks
     */
    public RiftPassing(ItemStack stack, boolean in, float now, Pose pose, Pool pool, Vec3 middle, int light) {
        float sunk = in ? square(part(now, 13, 26)) : square(1 - part(now, 4, 17));
        float soaked = in ? part(now, 1, 9) : 1 - part(now, 17, 29);
        float small = Mth.lerp(sunk, 1, SMALL);
        Vec3 pos = new Vec3(pose.pos().x, Mth.lerp(sunk, pose.pos().y, pool.height - UNDER), pose.pos().z);
        this.box = new RiftPackage(stack, new Pose(pos, pose.turn(), pose.width() * small, pose.height() * small), soaked,
            middle, light);
        this.isOver = sunk < 1;
        this.pool = pool;
        this.middle = middle.add(0, pool.height / 16, 0).toVector3f();
        float radius = in
            ? Mth.lerp(smooth(now, 3, 18), pool.radius, CLOSE) * (1 - smooth(now, 20, CLOSED_TICK))
            : CLOSE * smooth(now, 6, 13) + (pool.radius - CLOSE) * smooth(now, 13, 25);
        float closed = in ? smooth(now, 19, CLOSED_TICK) : 1 - smooth(now, 5, 12);
        float up = in ? smooth(now, 3, 17) * (1 - smooth(now, CLOSED_TICK, IN_TICKS))
            : smooth(now, 0, 7) * (1 - smooth(now, 12, 26));
        this.wave = new RiftWave(this.middle, radius, up * Mth.lerp(closed, WAVE, HILL),
            Mth.lerp(closed, RING_THICK, HILL_THICK), TURNING * now, pool.radius);
        this.glow = in ? smooth(now, 2, 16) * (1 - smooth(now, CLOSED_TICK, IN_TICKS))
            : smooth(now, 0, 6) * (1 - smooth(now, 16, OUT_TICKS));
    }

    private static float part(float now, float from, float to) {
        return Mth.clamp((now - from) / (to - from), 0, 1);
    }

    private static float smooth(float now, float from, float to) {
        return Mth.smoothstep(part(now, from, to));
    }

    private static float square(float part) {
        return part * part;
    }

    public void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (isOver)
            box.submit(poseStack, collector);
        wave.submit(poseStack, collector);
        Vector3f onPool = new Vector3f(middle).add(0, 0.01f, 0);
        light(poseStack, collector, onPool, new Quaternionf().rotationX(-Mth.HALF_PI), pool.radius * 1.2f, glow);
        Vector3f over = new Vector3f(middle).add(0, CLOSE / 16, 0);
        light(poseStack, collector, over, camera.orientation, HALO, 0.35f * glow);
    }

    /** A disc of light that fades out to its edge. */
    private static void light(PoseStack poseStack, SubmitNodeCollector collector, Vector3f at, Quaternionf facing,
        float radius, float strength) {
        if (strength <= 0)
            return;
        int colour = ARGB.color(Math.min(1, strength), GLOW);
        Quaternionf turned = new Quaternionf(facing);
        collector.submitCustomGeometry(poseStack, RiftRenderTypes.LIGHT, (pose, buffer) -> {
            for (int n = 0; n < 4; n++) {
                float u = n < 2 ? -1 : 1, v = n == 0 || n == 3 ? -1 : 1;
                Vector3f corner = new Vector3f(u, v, 0).mul(radius / 16).rotate(turned).add(at);
                buffer.addVertex(pose, corner).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            }
        });
    }
}
