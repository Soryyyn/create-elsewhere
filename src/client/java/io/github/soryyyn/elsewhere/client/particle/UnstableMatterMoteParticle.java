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

/** A speck that hangs still inside a Block of Unstable Matter: whoever flies through sees by it how fast they are. */
public class UnstableMatterMoteParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 6;

    protected UnstableMatterMoteParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        lifetime = 30 + random.nextInt(20);
        quadSize = 0.02f + random.nextFloat() * 0.02f;
    }

    @Override
    public void tick() {
        if (age++ >= lifetime)
            remove();
    }

    @Override
    public float getQuadSize(float partialTick) {
        float now = age + partialTick;
        return quadSize * Mth.clamp(Math.min(now, lifetime - now) / FADE_TICKS, 0, 1);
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
            return new UnstableMatterMoteParticle(level, x, y, z, sprites);
        }
    }
}
