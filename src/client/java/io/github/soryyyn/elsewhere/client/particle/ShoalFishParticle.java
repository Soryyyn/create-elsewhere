package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.client.depths.life.Shoal;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** One fish of a shoal: flat, seen from the side, and it flashes when that side turns to the eye. */
public class ShoalFishParticle extends SingleQuadParticle {
    private static final int GROWS = 20;
    private static final double DART = 5;
    private final float phase;
    private @Nullable Shoal shoal;
    private Vec3 spot = Vec3.ZERO, velocity = Vec3.ZERO;
    private float yaw, yawBefore, pitch;
    private int size;
    private boolean mirrored;

    protected ShoalFishParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        setSize(0.2f, 0.2f);
        quadSize = 0.17f + random.nextFloat() * 0.07f;
        phase = random.nextFloat() * Mth.TWO_PI;
    }

    public void follow(Shoal shoal, Vec3 spot) {
        this.shoal = shoal;
        this.spot = spot;
        velocity = shoal.velocity();
        yaw = yawBefore = heading();
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        yawBefore = yaw;
        age++;
        boolean leaves = shoal == null || shoal.isGone();
        size = Mth.clamp(size + (leaves ? -1 : 1), 0, GROWS);
        if (leaves && size == 0) {
            remove();
            return;
        }
        Vec3 at = new Vec3(x, y, z), eye = Minecraft.getInstance().gameRenderer.mainCamera().position(), away = at.subtract(eye);
        if (shoal != null) {
            Vec3 want = shoal.middle().add(spot.yRot(age * 0.015f + phase * 0.2f)).subtract(at).scale(0.07);
            velocity = velocity.lerp(shoal.velocity().add(want), 0.16);
        }
        double near = away.length();
        if (near < DART) {
            velocity = velocity.add(away.scale(0.3 * (1 - near / DART) / Math.max(near, 0.1)));
            if (shoal != null)
                shoal.frighten(eye);
        }
        move(velocity.x, velocity.y, velocity.z);
        yaw += Mth.wrapDegrees((heading() - yaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * 0.4f;
        pitch = (float) Mth.clamp(Math.atan2(velocity.y, velocity.horizontalDistance()), -0.7, 0.7);
    }

    private float heading() {
        return (float) Math.atan2(-velocity.z, velocity.x);
    }

    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Camera camera, Quaternionf rotation, float partialTick) {
        float turned = Mth.lerp(partialTick, yawBefore, yaw) + 0.3f * Mth.sin((age + partialTick) * 1.1f + phase);
        Vec3 eye = camera.position().subtract(Mth.lerp(partialTick, xo, x), Mth.lerp(partialTick, yo, y), Mth.lerp(partialTick, zo, z)).normalize();
        double facing = eye.x * Mth.sin(turned) + eye.z * Mth.cos(turned);
        // a quad is only seen from its front: from the other side it is turned round and its picture mirrored
        mirrored = facing < 0;
        float shine = 0.3f + 0.7f * (float) Math.pow(Math.abs(facing), 6);
        setColor(shine, shine, shine);
        super.extractRotatedQuad(state, camera, new Quaternionf().rotationY(mirrored ? turned + Mth.PI : turned).rotateZ(mirrored ? -pitch : pitch), partialTick);
    }

    @Override
    protected float getU0() {
        return mirrored ? super.getU1() : super.getU0();
    }

    @Override
    protected float getU1() {
        return mirrored ? super.getU0() : super.getU1();
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * size / GROWS;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xa, double ya, double za, RandomSource random) {
            return new ShoalFishParticle(level, x, y, z, sprites);
        }
    }
}
