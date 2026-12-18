package io.github.soryyyn.elsewhere.client.ruins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A glowing pixel in a colour of the growth at its place. It drifts up and now and then jumps a bit to the side. */
public class FlickerMoteParticle extends SingleQuadParticle {
    private static final float BIG = 0.034f;

    private final float full;

    private FlickerMoteParticle(ClientLevel level, double x, double y, double z, double ya, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        gravity = 0;
        friction = 1;
        lifetime = 70 + random.nextInt(80);
        full = 0.012f + random.nextFloat() * (BIG - 0.012f);
        quadSize = 0;
        xd = (random.nextFloat() - 0.5f) * 0.01f;
        yd = ya > 0 ? ya : 0.008f + random.nextFloat() * 0.02f;
        zd = (random.nextFloat() - 0.5f) * 0.01f;
        BlockPos pos = BlockPos.containing(x, y, z);
        int colour = random.nextInt(3) == 0 ? FlickerColours.growth(pos) : FlickerColours.tips(pos);
        setColor(ARGB.redFloat(colour), ARGB.greenFloat(colour), ARGB.blueFloat(colour));
    }

    @Override
    public void tick() {
        super.tick();
        quadSize = full * Mth.clamp(Math.min(age, lifetime - age) / 12f, 0, 1);
        if (random.nextInt(40) == 0)
            setPos(x + (random.nextInt(3) - 1) * 0.12, y, z + (random.nextInt(3) - 1) * 0.12);
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new FlickerMoteParticle(level, x, y, z, ya, sprites);
        }
    }
}
