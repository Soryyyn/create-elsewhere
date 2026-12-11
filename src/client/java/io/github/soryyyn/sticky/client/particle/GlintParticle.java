package io.github.soryyyn.sticky.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

/**
 * A small star that twinkles in and out where it is, just off a face, and glows in the dark (sprites from
 * tools/grease_particles.py): grease_glint in the wax palette on a greased machine, quick_ox_glint in the Swiftness
 * colours on copper a Quick Ox aged.
 */
public class GlintParticle extends SingleQuadParticle {
    private final SpriteSet sprites;

    protected GlintParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        hasPhysics = false;
        gravity = 0;
        setParticleSpeed(0, 0, 0);
        // a sprite pixel a little under a block's pixel
        quadSize = 0.1f + random.nextFloat() * 0.04f;
        setLifetime(8 + random.nextInt(7));
        setSpriteFromAge(sprites);
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.addSmoothBlockEmission(super.getLightCoords(partialTick), 1);
    }

    @Override
    public void tick() {
        super.tick();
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
            return new GlintParticle(level, x, y, z, sprites);
        }
    }
}
