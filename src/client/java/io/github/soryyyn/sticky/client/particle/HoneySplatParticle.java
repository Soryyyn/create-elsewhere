package io.github.soryyyn.sticky.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * A blob of honey thrown off as a Mechanical Bee squelches through a block: big and gooey, flung out, falling, and
 * sticking where it lands before it shrinks away.
 */
public class HoneySplatParticle extends SingleQuadParticle {
    protected HoneySplatParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = true;
        gravity = 0.9f;
        friction = 0.9f;
        lifetime = 30 + random.nextInt(25);
        quadSize = 0.12f + random.nextFloat() * 0.16f;
        // a little lighter or darker: honey is never one colour
        float shade = 0.85f + random.nextFloat() * 0.15f;
        setColor(shade, shade * (0.92f + random.nextFloat() * 0.08f), shade * 0.9f);
        xd = xa;
        yd = ya;
        zd = za;
    }

    @Override
    public void tick() {
        super.tick();
        if (onGround) {
            // stuck where it landed
            xd = 0;
            zd = 0;
        }
        int left = lifetime - age;
        if (left < 8)
            quadSize *= 0.82f;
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
            return new HoneySplatParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
