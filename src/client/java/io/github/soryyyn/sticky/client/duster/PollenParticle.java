package io.github.soryyyn.sticky.client.duster;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * A puff of pollen: leaves the duster at the given speed, slows down by 8% a tick, drifts and wobbles a little, sinks
 * slowly, grows and fades out. Golden, in a few shades.
 */
public class PollenParticle extends SingleQuadParticle {
    private static final int[] SHADES = {0xF7D44A, 0xF2B627, 0xFFE98A, 0xE8A93A};
    private final float startSize;
    private final float spin;

    protected PollenParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
        SpriteSet sprites, RandomSource random) {
        super(level, x, y, z, sprites.get(random));
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        friction = 0.92f;
        gravity = 0.06f;
        lifetime = 32 + random.nextInt(18);
        hasPhysics = true;
        int shade = SHADES[random.nextInt(SHADES.length)];
        setColor((shade >> 16 & 255) / 255f, (shade >> 8 & 255) / 255f, (shade & 255) / 255f);
        startSize = quadSize = 0.05f + random.nextFloat() * 0.07f;
        spin = (random.nextFloat() - 0.5f) * 0.2f;
        roll = random.nextFloat() * 6.28f;
        oRoll = roll;
    }

    @Override
    public void tick() {
        oRoll = roll;
        roll += spin;
        super.tick();
        // drift: a breath of air pushes it around a little
        xd += (random.nextFloat() - 0.5f) * 0.004f;
        yd += (random.nextFloat() - 0.5f) * 0.003f;
        zd += (random.nextFloat() - 0.5f) * 0.004f;
        float life = age / (float) lifetime;
        quadSize = startSize * (1 + life * 0.8f);
        setAlpha(life < 0.6f ? 0.9f : 0.9f * (1 - (life - 0.6f) / 0.4f));
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
            double xd, double yd, double zd, RandomSource random) {
            return new PollenParticle(level, x, y, z, xd, yd, zd, sprites, random);
        }
    }
}
