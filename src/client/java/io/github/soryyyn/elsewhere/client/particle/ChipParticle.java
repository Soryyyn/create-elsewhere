package io.github.soryyyn.elsewhere.client.particle;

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

/** A chip of what a Pressure Wind tears along, or a mote of the dust of the comets: it tumbles the way it was sent, flutters up and down, and is gone. */
public class ChipParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 6;
    private static int alive;
    private final float spin, flutter, phase;
    private final int lit;

    protected ChipParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, ColorParticleOption colour, SpriteSet sprites,
        float size, int lit) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        xd = xa;
        yd = ya;
        zd = za;
        hasPhysics = false;
        lifetime = 24 + random.nextInt(26);
        quadSize = size * (0.7f + 0.6f * random.nextFloat());
        this.lit = lit;
        float light = 0.75f + 0.25f * random.nextFloat();
        setColor(colour.getRed() * light, colour.getGreen() * light, colour.getBlue() * light);
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        spin = (random.nextFloat() - 0.5f) * 0.8f;
        flutter = 0.02f + random.nextFloat() * 0.05f;
        phase = random.nextFloat() * Mth.TWO_PI;
        alive++;
    }

    /** How many fly now. */
    public static int alive() {
        return alive;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        roll += spin;
        move(xd, yd + flutter * Mth.sin(age * 0.5f + phase), zd);
    }

    @Override
    public void remove() {
        if (!removed)
            alive--;
        super.remove();
    }

    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        float now = age + partialTick;
        alpha = Mth.clamp(Math.min(now, lifetime - now) / FADE_TICKS, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    /** The End is dark where no lamp stands: the chips catch what light there is, as if a lamp stood near. */
    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.max(super.getLightCoords(partialTick), LightCoordsUtil.pack(lit, 0));
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    /** Chips of end stone and grit, as big as the bits a broken block leaves. */
    public record Wind(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new ChipParticle(level, x, y, z, xa, ya, za, options, sprites, 0.1f, 11);
        }
    }

    /** Dust of the comets, small and a little brighter, as if they still held some of the comets' light. */
    public record CometDust(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new ChipParticle(level, x, y, z, xa, ya, za, options, sprites, 0.045f, 14);
        }
    }
}
