package io.github.soryyyn.elsewhere.client.gullet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.gullet.SoakedPackage.Pose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A package on its way through a gullet. Going in it soaks up Gloam until it is as dark as the pool, and square rings
 * slide down round it and take it into the pool, which shines. Coming out it rises dark with the rings, and then the
 * Gloam drains from it.
 */
public final class GloamPassing {
    public static final int IN_TICKS = ElsewhereConfig.GULLET_IN_TICKS, OUT_TICKS = ElsewhereConfig.GULLET_OUT_TICKS;
    /** The tick of the way in that the package starts to sink. */
    static final int SINK_TICK = 13;
    /** The tick of the way in that the package is gone. */
    static final int GONE_TICK = 27;
    /** How far under the surface a package is out of sight, in pixels. */
    static final float UNDER = 6;
    /** How small it is there. */
    private static final float SMALL = 0.75f;

    /** When each ring round the package sets off on the way in and on the way out, and how long it takes. */
    private static final int[] HOOPS_IN = {5, 10, 15}, HOOPS_OUT = {3, 7, 11};
    private static final int HOOP_TICKS = 13;
    private static final float HOOP_LINE = 1;
    /** How far it is from the middle to a ring, far from the pool and at it, in pixels: the package turns inside it. */
    private static final float WIDE = 10, NARROW = 6.5f;
    /** How far over the middle of a hovering package a ring starts, in pixels. */
    private static final float OVER = 6;
    private static final int HOOP = 0xFF6A48C4;

    private static final int GLOW = 0x6A48C4;
    /** The light over the pool, in layers so that it has no hard edge: how far each is from the middle, in pixels. */
    private static final int[] SHINE = {3, 5, 7, 9, 11, 13};
    private static final float SHINE_HEIGHT = 22, SHINE_STRENGTH = 0.12f;

    /**
     * The pool a package goes through.
     *
     * @param height of its surface, in pixels
     * @param radius in pixels
     */
    public record Pool(float height, float radius) {
    }

    private final SoakedPackage box;
    private final boolean isOver;
    private final List<GloamHoop> hoops = new ArrayList<>();
    private final Pool pool;
    private final Vector3f middle;
    private final float glow;

    /**
     * @param now    the ticks since it set off
     * @param pose   where the package is if it isn't under the surface
     * @param middle where the pose is measured from, in blocks
     */
    public GloamPassing(ItemStack stack, boolean in, float now, Pose pose, Pool pool, Vec3 middle, int light) {
        float sunk = in ? square(part(now, SINK_TICK, GONE_TICK - 1)) : square(1 - part(now, 4, 17));
        float soaked = in ? part(now, 1, 9) : 1 - part(now, 17, 29);
        float small = Mth.lerp(sunk, 1, SMALL);
        Vec3 pos = new Vec3(pose.pos().x, Mth.lerp(sunk, pose.pos().y, pool.height - UNDER), pose.pos().z);
        this.box = new SoakedPackage(stack, new Pose(pos, pose.turn(), pose.width() * small, pose.height() * small), soaked,
            middle, light);
        this.isOver = sunk < 1;
        this.pool = pool;
        this.middle = middle.add(0, pool.height / 16, 0).toVector3f();
        this.glow = in ? smooth(now, 2, 14) * (1 - smooth(now, GONE_TICK, IN_TICKS))
            : smooth(now, 0, 6) * (1 - smooth(now, 16, OUT_TICKS));
        float top = (float) pose.pos().y + OVER - pool.height;
        for (int start : in ? HOOPS_IN : HOOPS_OUT) {
            float down = in ? part(now, start, start + HOOP_TICKS) : 1 - part(now, start, start + HOOP_TICKS);
            if (down <= 0 || down >= 1)
                continue;
            float height = Mth.lerp(square(down), top, -1);
            hoops.add(new GloamHoop(new Vector3f(this.middle).add(0, height / 16, 0),
                Mth.lerp(smooth(down, 0, 0.6f), WIDE, NARROW), HOOP_LINE * smooth(down, 0, 0.35f), HOOP));
        }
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

    public void submit(PoseStack poseStack, SubmitNodeCollector collector) {
        if (isOver)
            box.submit(poseStack, collector);
        if (!hoops.isEmpty())
            collector.submitCustomGeometry(poseStack, GloamRenderTypes.PLAIN,
                (pose, buffer) -> hoops.forEach(hoop -> hoop.draw(pose, buffer)));
        if (glow > 0)
            collector.submitCustomGeometry(poseStack, GloamRenderTypes.LIGHT, this::shine);
    }

    /** A disc of light on the pool, and light over its middle that fades out upwards. */
    private void shine(PoseStack.Pose pose, VertexConsumer buffer) {
        float wide = pool.radius * 1.3f, over = 0.2f;
        int onPool = ARGB.color(glow, GLOW), upwards = ARGB.color(SHINE_STRENGTH * glow, GLOW);
        corner(pose, buffer, onPool, -wide, over, -wide, -1, -1);
        corner(pose, buffer, onPool, -wide, over, wide, -1, 1);
        corner(pose, buffer, onPool, wide, over, wide, 1, 1);
        corner(pose, buffer, onPool, wide, over, -wide, 1, -1);
        for (int off : SHINE)
            for (int side = 0; side < 4; side++) {
                float x = off * (side == 0 ? 1 : side == 2 ? -1 : 0), z = off * (side == 1 ? 1 : side == 3 ? -1 : 0);
                float top = SHINE_HEIGHT - off;
                corner(pose, buffer, upwards, x - z, over, z + x, 0, 0);
                corner(pose, buffer, upwards, x + z, over, z - x, 0, 0);
                corner(pose, buffer, upwards, x + z, top, z - x, 0, 1);
                corner(pose, buffer, upwards, x - z, top, z + x, 0, 1);
            }
    }

    /** @param u how far from the middle of the light, with v; it is out at 1 */
    private void corner(PoseStack.Pose pose, VertexConsumer buffer, int colour, float x, float y, float z, float u,
        float v) {
        buffer.addVertex(pose, middle.x + x / 16, middle.y + y / 16, middle.z + z / 16).setColor(colour).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
