package io.github.soryyyn.elsewhere.client.ruins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** A crumb that comes off Fallstone and falls up, faster and faster. */
public class FallstoneBitParticle extends SingleQuadParticle {
    private FallstoneBitParticle(ClientLevel level, double x, double y, double z, double ya, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        gravity = -0.012f - random.nextFloat() * 0.012f;
        friction = 0.98f;
        lifetime = 60 + random.nextInt(80);
        quadSize = 0.02f + random.nextFloat() * 0.05f;
        xd = (random.nextFloat() - 0.5f) * 0.01f;
        yd = ya;
        zd = (random.nextFloat() - 0.5f) * 0.01f;
    }

    @Override
    public void tick() {
        super.tick();
        if (lifetime - age < 12)
            quadSize *= 0.82f;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new FallstoneBitParticle(level, x, y, z, ya, sprites);
        }
    }
}
