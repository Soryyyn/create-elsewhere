package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BaseAshSmokeParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;

/** Vanilla's white smoke in the colour it is given. */
public class SteamParticle extends BaseAshSmokeParticle {
    protected SteamParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, ColorParticleOption steam,
        SpriteSet sprites) {
        super(level, x, y, z, 0.1F, 0.1F, 0.1F, xa, ya, za, 1, sprites, 0, 8, -0.1F, true);
        float shade = 0.9F + random.nextFloat() * 0.1F;
        setColor(steam.getRed() * shade, steam.getGreen() * shade, steam.getBlue() * shade);
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption steam, ClientLevel level, double x, double y, double z, double xa, double ya, double za,
            RandomSource random) {
            return new SteamParticle(level, x, y, z, xa, ya, za, steam, sprites);
        }
    }
}
