package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A speck circling down into a Gloam Gullet, the way its pool turns: faster and smaller towards the middle, where it is
 * swallowed.
 */
public class GloamPullParticle extends SingleQuadParticle {
    private static final float TURNS = 1.75f;
    private static final float SWALLOWED_FROM = 0.65f;
    private static final int APPEAR_TICKS = 8;

    private final Vec3 pool;
    private final double distance, height, angle;

    protected GloamPullParticle(ClientLevel level, Vec3 from, Vec3 toPool, SpriteSet sprites) {
        super(level, from.x, from.y, from.z, sprites.get(level.getRandom()));
        pool = from.add(toPool);
        distance = toPool.horizontalDistance();
        height = -toPool.y;
        angle = Math.atan2(-toPool.z, -toPool.x);
        lifetime = 55 + random.nextInt(15);
        quadSize = 0.02f + random.nextFloat() * 0.015f;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        double done = age / (double) lifetime, left = 1 - done;
        double out = distance * Math.pow(left, 0.8);
        double at = angle + TURNS * Mth.TWO_PI * done * (0.4 + 0.6 * done);
        setPos(pool.x + Math.cos(at) * out, pool.y + 0.02 + height * left * left, pool.z + Math.sin(at) * out);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float now = age + partialTick;
        float shrinking = Mth.clamp((1 - now / lifetime) / (1 - SWALLOWED_FROM), 0, 1);
        return quadSize * Math.min(1, now / APPEAR_TICKS) * shrinking;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new GloamPullParticle(level, new Vec3(x, y, z), new Vec3(xa, ya, za), sprites);
        }
    }
}
