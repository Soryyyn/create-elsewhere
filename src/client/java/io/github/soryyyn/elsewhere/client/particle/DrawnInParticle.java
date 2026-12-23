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

/** A speck that is drawn into a Foot Valve: it whirls round it the way its cube turns, closer and faster, until it is in the cube. */
public class DrawnInParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 5;
    private final double middleX, middleY, middleZ, far, high;
    private final float from, whirls;
    private float nearness = 1;

    protected DrawnInParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, ColorParticleOption colour,
        SpriteSet sprites) {
        super(level, x + xa, y + ya, z + za, sprites.get(level.getRandom()));
        hasPhysics = false;
        middleX = x;
        middleY = y;
        middleZ = z;
        far = Math.sqrt(xa * xa + za * za);
        high = ya;
        from = (float) Mth.atan2(za, xa);
        whirls = 2.6F + random.nextFloat() * 0.2F;
        lifetime = (int) (7 + 6 * Math.sqrt(far * far + high * high));
        float large = random.nextFloat();
        quadSize = 0.012F + large * large * large * 0.06F;
        float bright = 0.8F + random.nextFloat() * 0.2F;
        setColor(colour.getRed() * bright, colour.getGreen() * bright, colour.getBlue() * bright);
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
        float gone = (float) age / lifetime;
        float drawn = gone * gone;
        float angle = from - whirls * drawn;
        double away = far * (1 - drawn);
        setPos(middleX + Mth.cos(angle) * away, middleY + high * (1 - drawn), middleZ + Mth.sin(angle) * away);
    }

    /** Smaller the closer it is to the eye: right before it, it would be a big plain square. */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        nearness = Mth.clamp(Mth.sqrt(x * x + y * y + z * z) / 3, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * nearness * Mth.clamp((age + partialTick) / FADE_TICKS, 0, 1);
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
            return new DrawnInParticle(level, x, y, z, xa, ya, za, options, sprites);
        }
    }
}
