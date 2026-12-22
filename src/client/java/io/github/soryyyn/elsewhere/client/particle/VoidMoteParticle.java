package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;

/** A speck of light that drifts through the void for some seconds. */
public class VoidMoteParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 25;
    /** How much faster the hole under the Event Horizon pulls them at the bottom than at the top, in blocks a tick. */
    private static final double PULL = 0.3;
    private final float phase;
    private float nearness = 1;

    protected VoidMoteParticle(ClientLevel level, double x, double y, double z, double falls, ColorParticleOption colour, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        lifetime = 120 + random.nextInt(140);
        quadSize = 0.012f + random.nextFloat() * 0.016f;
        phase = random.nextFloat() * Mth.TWO_PI;
        yd = falls != 0 ? falls * (0.6 + random.nextDouble()) : (random.nextDouble() - 0.4) * 0.02;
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
        float turn = phase + age * 0.03f;
        move(Mth.sin(turn) * 0.012, yd, Mth.cos(turn * 0.8f) * 0.012);
    }

    /** Smaller the closer it is to the eye: right before it, it would be a big plain square. */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        nearness = Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - 1) / 5, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float now = age + partialTick;
        return quadSize * nearness * Mth.clamp(Math.min(now, lifetime - now) / FADE_TICKS, 0, 1);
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
        /** In a Black Frost the motes that hang in the void die away and leave it to the frost. Dust that falls still falls. */
        @Override
        public @Nullable Particle createParticle(ColorParticleOption options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            if (ya == 0 && random.nextFloat() < EndWeather.strength(level, Kind.BLACK_FROST, 0))
                return null;
            double deep = Mth.clamp((Depth.EVENT_HORIZON.top - y) / (Depth.EVENT_HORIZON.top - Depth.BOTTOM), 0, 1);
            return new VoidMoteParticle(level, x, y, z, ya == 0 && deep > 0 ? -0.05 - PULL * deep : ya, options, sprites);
        }
    }
}
