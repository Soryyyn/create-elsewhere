package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;

/**
 * A speck of frost that hangs in the air of a Black Frost: it lights up and goes out again where it is. Now and then one catches the
 * light and flashes, like diamond dust; one in a few is a flake, bigger, that turns slowly.
 */
public class FrostGlintParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 25, SPECKS = 3, FLAKE = 3, SPARKLE = 4, FLASHES = 4;
    private final SpriteSet sprites;
    private final boolean flake;
    private final int speck;
    /** The tick it flashes, or -1 if it never does. */
    private final int flashAt;
    private final float spin;
    private float nearness = 1, flash;

    protected FrostGlintParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        speck = random.nextInt(SPECKS);
        hasPhysics = false;
        lifetime = 70 + random.nextInt(70);
        flake = random.nextInt(6) == 0;
        flashAt = !flake && random.nextInt(5) < 2 ? FLASHES + random.nextInt(lifetime - 2 * FLASHES) : -1;
        spin = flake ? (random.nextBoolean() ? 1 : -1) * (0.01f + random.nextFloat() * 0.02f) : 0;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        quadSize = flake ? 0.09f + random.nextFloat() * 0.06f : 0.05f + random.nextFloat() * 0.04f;
        setSprite(sprites.get(flake ? FLAKE : speck, SPARKLE));
    }

    @Override
    public void tick() {
        oRoll = roll;
        roll += spin;
        if (age++ >= lifetime)
            remove();
        if (flashAt >= 0)
            setSprite(sprites.get(Math.abs(age - flashAt) < FLASHES ? SPARKLE : speck, SPARKLE));
    }

    /** Smaller the closer it is to the eye: right before it, it would be a big plain square. */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        float now = age + partialTick;
        flash = flashAt < 0 ? 0 : Mth.clamp(1 - Math.abs(now - flashAt) / FLASHES, 0, 1);
        alpha = Math.max(Mth.clamp(Math.min(now, lifetime - now) / FADE_TICKS, 0, 1) * (flake ? 0.85f : 0.7f), flash);
        nearness = Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - 1) / 5, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * nearness * (1 + 2.5f * flash);
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new FrostGlintParticle(level, x, y, z, sprites);
        }
    }
}
