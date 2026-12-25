package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A flake of snow that sinks off a frosted machine, sways, lies on the floor for a moment and melts. */
public class SnowParticle extends SingleQuadParticle {
    private static final int MELTS = 12, LIES = 20;
    /** Half of a picture of eight pixels, each a 48th of a block. */
    private static final float SIZE = 4 / 48F, SLOWS = 0.85F;
    private final float sways, phase, sinks;

    protected SnowParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        xd = xa;
        yd = ya;
        zd = za;
        lifetime = 70 + random.nextInt(50);
        quadSize = SIZE;
        sinks = 0.022F + random.nextFloat() * 0.014F;
        sways = 0.004F + random.nextFloat() * 0.006F;
        phase = random.nextFloat() * Mth.TWO_PI;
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
        if (onGround) {
            lifetime = Math.min(lifetime, age + LIES);
            return;
        }
        xd *= SLOWS;
        yd = Mth.lerp(0.15, yd, -sinks);
        zd *= SLOWS;
        float sway = Mth.sin(phase + age * 0.18F) * sways;
        move(xd + sway * Mth.cos(phase), yd, zd + sway * Mth.sin(phase));
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * Mth.clamp((lifetime - age - partialTick) / MELTS, 0, 1);
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xa, double ya, double za,
            RandomSource random) {
            return new SnowParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
