package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.Camera;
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

/**
 * A bright head with a tail of squares behind it, round a Gloam Rift's middle the way its pool turns: either from
 * outside into the middle, or out of it to the rim. It stays low over the pool and only ever sinks.
 */
public class GloamCometParticle extends SingleQuadParticle {
    private static final int TAIL = 14;
    /** Ticks between one square of the tail and the next. */
    private static final float SPACING = 0.45f;
    private static final float TURNS = 1.1f, JET_TURNS = 0.7f;

    private final Vec3 pool;
    private final double distance, height, angle;
    private final boolean jet;
    private final float headSize;

    GloamCometParticle(ClientLevel level, Vec3 pool, Vec3 out, boolean jet, SpriteSet sprites) {
        super(level, pool.x, pool.y + 0.1, pool.z, sprites.get(level.getRandom()));
        this.pool = pool;
        this.jet = jet;
        distance = out.horizontalDistance();
        height = out.y;
        angle = Math.atan2(out.z, out.x);
        lifetime = 22 + random.nextInt(8);
        headSize = 0.03f + random.nextFloat() * 0.015f;
    }

    @Override
    public void tick() {
        if (age++ >= lifetime + TAIL * SPACING)
            remove();
    }

    private Vec3 at(float done) {
        float left = 1 - done;
        double out, up, at;
        if (jet) {
            out = distance * (1 - left * left);
            up = height * left;
            at = angle + JET_TURNS * Mth.TWO_PI * (1 - left * left);
        } else {
            out = distance * Math.pow(left, 0.9);
            up = height * left;
            at = angle + TURNS * Mth.TWO_PI * Math.pow(done, 1.5);
        }
        return pool.add(Math.cos(at) * out, 0.02 + up, Math.sin(at) * out);
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        Quaternionf rotation = new Quaternionf();
        getFacingCameraMode().setRotation(rotation, camera, partialTick);
        float now = Math.max(0, age - 1 + partialTick);
        for (int i = 0; i < TAIL; i++) {
            float done = (now - i * SPACING) / lifetime;
            if (done < 0 || done > 1)
                continue;
            Vec3 at = at(done).subtract(camera.position());
            float shade = 1 - 0.5f * i / TAIL;
            setColor(shade, shade, shade);
            quadSize = headSize * (1 - i / (float) TAIL) * Math.min(1, 5 * (1 - done));
            extractRotatedQuad(state, rotation, (float) at.x, (float) at.y, (float) at.z, partialTick);
        }
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    public record Provider(SpriteSet sprites, boolean jet) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            Vec3 from = new Vec3(x, y, z), way = new Vec3(xa, ya, za);
            return jet ? new GloamCometParticle(level, from, way, true, sprites)
                : new GloamCometParticle(level, from.add(way), way.scale(-1), false, sprites);
        }
    }
}
