package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;

/** The cold fire a comet leaves behind: almost white at first, then in the colour of its crystal, then violet, and smaller all the time. */
public class CometTrailParticle extends SingleQuadParticle {
    private static final int COLD = 0x4A3A9C;
    private final SpriteSet sprites;
    private final int colour;
    private float larger = 1;

    protected CometTrailParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, int colour, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.colour = colour;
        hasPhysics = false;
        boolean spark = random.nextInt(6) == 0;
        lifetime = spark ? 34 + random.nextInt(26) : 10 + random.nextInt(14);
        quadSize = spark ? 0.09f : 0.2f + random.nextFloat() * 0.16f;
        xd = xa + random.nextGaussian() * 0.018;
        yd = ya + random.nextGaussian() * 0.018;
        zd = za + random.nextGaussian() * 0.018;
        friction = 0.93f;
        gravity = spark ? 0.02f : 0;
        colour();
    }

    @Override
    public void tick() {
        super.tick();
        colour();
    }

    private void colour() {
        setSpriteFromAge(sprites);
        cool((float) age / lifetime);
    }

    public static int rgb(ColorParticleOption options) {
        return ARGB.colorFromFloat(1, options.getRed(), options.getGreen(), options.getBlue());
    }

    /** The colour it has after so much of its life, from 0 to 1. */
    private void cool(float gone) {
        int now = gone < 0.45f ? ARGB.srgbLerp(0.15f + gone * 1.9f, 0xFFFFFFFF, colour) : ARGB.srgbLerp((gone - 0.45f) * 1.6f, colour, ARGB.opaque(COLD));
        setColor(ARGB.redFloat(now), ARGB.greenFloat(now), ARGB.blueFloat(now));
    }

    /** Larger from afar, where it would be thinner than a pixel. */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        larger = 1 + Mth.sqrt(x * x + y * y + z * z) / 70;
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * larger * (1 - 0.6f * Math.min(1, (age + partialTick) / lifetime));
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
            return new CometTrailParticle(level, x, y, z, xa, ya, za, rgb(options), sprites);
        }
    }
}
