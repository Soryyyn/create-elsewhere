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

/**
 * A speck between a gap of a Voidport's door and a place off it, given as the speed. Inward it races into
 * the gap, faster and faster; outward it shoots off, is held up by the air and shrinks away.
 * The less opaque its colour is given, the bigger it is, up to six times: around a train they have to be.
 */
public class RushParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 3;
    private final double gapX, gapY, gapZ, offX, offY, offZ;
    private final boolean inward;
    private float nearness = 1;

    private RushParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, ColorParticleOption colour, SpriteSet sprites,
        boolean inward) {
        super(level, inward ? x + xa : x, inward ? y + ya : y, inward ? z + za : z, sprites.get(level.getRandom()));
        hasPhysics = false;
        gapX = x;
        gapY = y;
        gapZ = z;
        offX = xa;
        offY = ya;
        offZ = za;
        this.inward = inward;
        lifetime = inward ? (int) (4 + 4 * Math.sqrt(xa * xa + ya * ya + za * za)) : 9 + random.nextInt(9);
        float large = random.nextFloat();
        quadSize = (0.012F + large * large * large * 0.024F) * (1 + 5 * (1 - colour.getAlpha()));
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
        float gone = (float) age / lifetime, left = 1 - gone;
        float off = inward ? 1 - gone * gone : 1 - left * left * left;
        setPos(gapX + offX * off, gapY + offY * off, gapZ + offZ * off);
    }

    /** Smaller the closer it is to the eye: right before it, it would be a big plain square. */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        nearness = Mth.clamp(Mth.sqrt(x * x + y * y + z * z) / 3, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float grown = inward ? (age + partialTick) / FADE_TICKS : (lifetime - age - partialTick) / lifetime * 1.6F;
        return quadSize * nearness * Mth.clamp(grown, 0, 1);
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    public record Provider(SpriteSet sprites, boolean inward) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption options, ClientLevel level, double x, double y, double z, double xa, double ya, double za,
            RandomSource random) {
            return new RushParticle(level, x, y, z, xa, ya, za, options, sprites, inward);
        }
    }
}
