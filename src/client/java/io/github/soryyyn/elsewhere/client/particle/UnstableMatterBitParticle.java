package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * A speck of Unstable Matter, a single pixel big (1/16 of a block), off a sampled mob, an unstable copy or a Cloning Chamber: it drifts
 * off, sinks and is gone in a moment.
 */
public class UnstableMatterBitParticle extends SingleQuadParticle {
    protected UnstableMatterBitParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = true;
        gravity = 0.35f;
        friction = 0.9f;
        lifetime = 8 + random.nextInt(10);
        quadSize = 0.028f + random.nextFloat() * 0.012f;
        xd = xa;
        yd = ya;
        zd = za;
    }

    @Override
    public void tick() {
        super.tick();
        if (onGround) {
            xd = 0;
            zd = 0;
        }
        if (lifetime - age < 4)
            quadSize *= 0.75f;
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
            return new UnstableMatterBitParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
