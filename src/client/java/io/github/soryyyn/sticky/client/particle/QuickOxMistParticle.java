package io.github.soryyyn.sticky.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * A puff of Quick Ox mist settling on copper it aged: vanilla's cloud puff (generic_7 to generic_0), tinted between the
 * Swiftness potion's colour and a pale cyan, see-through. It drifts the way it was sent, slows, swells a little and
 * fades away.
 */
public class QuickOxMistParticle extends SingleQuadParticle {
    /** The Swiftness potion's colour (33EBFF) and its palest tint (C8F8FF), as 0 to 1. */
    private static final float[] DEEP = {0x33 / 255f, 0xEB / 255f, 0xFF / 255f}, PALE = {0xC8 / 255f, 0xF8 / 255f, 1f};
    private static final float START_ALPHA = 0.45f;

    private final SpriteSet sprites;
    private final float startSize;

    protected QuickOxMistParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        hasPhysics = true;
        gravity = 0.004f;
        friction = 0.9f;
        setParticleSpeed(xa, ya, za);
        startSize = 0.16f + random.nextFloat() * 0.1f;
        quadSize = startSize;
        setLifetime(16 + random.nextInt(10));
        float pale = 0.55f + random.nextFloat() * 0.45f;
        setColor(Mth.lerp(pale, DEEP[0], PALE[0]), Mth.lerp(pale, DEEP[1], PALE[1]), Mth.lerp(pale, DEEP[2], PALE[2]));
        setAlpha(START_ALPHA);
        setSpriteFromAge(sprites);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public void tick() {
        super.tick();
        setSpriteFromAge(sprites);
        float life = Math.min(1, age / (float) lifetime);
        quadSize = startSize * (1 + 0.5f * life);
        // full for the first half, then fades out
        setAlpha(START_ALPHA * Math.min(1, 2 * (1 - life)));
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
