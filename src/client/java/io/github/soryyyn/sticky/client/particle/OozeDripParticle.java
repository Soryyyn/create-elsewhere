package io.github.soryyyn.sticky.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * A drop of ooze, a single pixel big, under a Slimeline that carries charge: it hangs from the hose a moment, then
 * falls and is gone where it lands.
 */
public class OozeDripParticle extends SingleQuadParticle {
    /** Ticks it still hangs before it falls. */
    private int hang;

    protected OozeDripParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = true;
        gravity = 0;
        xd = 0;
        yd = 0;
        zd = 0;
        hang = 4 + random.nextInt(8);
        lifetime = 80;
        // a pixel: 1/16 of a block across
        quadSize = 0.03f;
    }

    @Override
    public void tick() {
        if (hang > 0 && --hang == 0)
            gravity = 0.9f;
        super.tick();
        if (onGround)
            remove();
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
            return new OozeDripParticle(level, x, y, z, sprites);
        }
    }
}
