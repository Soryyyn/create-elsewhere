package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * A speck of Gloam rising from an Abyssal Pulley's hose while it draws from the void: a pixel big, it drifts up the
 * hose and fades.
 */
public class GloamRiseParticle extends SingleQuadParticle {
    protected GloamRiseParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        gravity = -0.02f;
        friction = 0.96f;
        lifetime = 30 + random.nextInt(30);
        quadSize = 0.03f + random.nextFloat() * 0.02f;
        xd = xa + (random.nextFloat() - 0.5f) * 0.01f;
        yd = ya;
        zd = za + (random.nextFloat() - 0.5f) * 0.01f;
    }

    @Override
    public void tick() {
        super.tick();
        if (lifetime - age < 6)
            quadSize *= 0.8f;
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
            return new GloamRiseParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
