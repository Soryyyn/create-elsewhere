package io.github.soryyyn.sticky.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * A drop of Quick Ox in a spray: the grease glint's star in the Swiftness colours (textures/particle/quick_ox_mist_*,
 * from tools/grease_particles.py), flying the way it was sprayed and twinkling as it goes; it stops where it hits a
 * block and twinkles out there.
 */
public class QuickOxMistParticle extends GreaseGlintParticle {
    protected QuickOxMistParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, sprites);
        hasPhysics = true;
        friction = 0.94f;
        gravity = 0.04f;
        setSize(0.05f, 0.05f);
        setParticleSpeed(xa, ya, za);
        quadSize = 0.06f + random.nextFloat() * 0.05f;
        setLifetime(10 + random.nextInt(8));
        setSpriteFromAge(sprites);
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new QuickOxMistParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
