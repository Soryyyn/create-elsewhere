package io.github.soryyyn.sticky.client.particle;

import io.github.soryyyn.sticky.grease.Grease;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

/**
 * A glint of wax on a greased machine: vanilla's waxing glow (same sprites, drift and life), but in a colour of the
 * wax palette ({@link Grease#WAX_PALETTE}) instead of copper wax's orange.
 */
public class GreaseGlintParticle extends SingleQuadParticle {
    private final SpriteSet sprites;

    protected GreaseGlintParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, xa, ya, za, sprites.first());
        this.sprites = sprites;
        friction = 0.96f;
        speedUpWhenYMotionIsBlocked = true;
        quadSize *= 0.75f;
        hasPhysics = false;
        int color = Grease.WAX_PALETTE[random.nextInt(Grease.WAX_PALETTE.length)];
        setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        setParticleSpeed(xa * 0.005, ya * 0.01, za * 0.005);
        setLifetime(10 + random.nextInt(30));
        setSpriteFromAge(sprites);
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.addSmoothBlockEmission(super.getLightCoords(partialTick),
            (age + partialTick) / lifetime);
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
            return new GreaseGlintParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
