package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A mote of light off a blossom of the End biomes. It drifts up, swaying, for some seconds. */
public class BloomMoteParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 20;
    private final float phase;

    protected BloomMoteParticle(ClientLevel level, double x, double y, double z, ColorParticleOption colour, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        lifetime = 100 + random.nextInt(100);
        quadSize = 0.03f + random.nextFloat() * 0.03f;
        phase = random.nextFloat() * Mth.TWO_PI;
        yd = 0.012 + random.nextDouble() * 0.02;
        setColor(colour.getRed(), colour.getGreen(), colour.getBlue());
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
        float turn = phase + age * 0.05f;
        move(Mth.sin(turn) * 0.008, yd, Mth.cos(turn * 0.7f) * 0.008);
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

    public record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new BloomMoteParticle(level, x, y, z, options, sprites);
        }
    }
}
