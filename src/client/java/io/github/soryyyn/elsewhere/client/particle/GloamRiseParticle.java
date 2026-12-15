package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.fluid.GloamFluid;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FluidState;

/**
 * A speck of Gloam rising slowly: round an Abyssal Pulley's hose while it draws, into the underside of a pool, and
 * where a block of Gloam vanishes. Most are tiny, one in five is big. It is gone when it rises into Gloam.
 */
public class GloamRiseParticle extends SingleQuadParticle {
    /** It has been outside Gloam. A vanishing block's specks start in it: they can arrive before the block is gone. */
    private boolean out;

    protected GloamRiseParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        gravity = -0.007f;
        friction = 0.96f;
        lifetime = 50 + random.nextInt(40);
        quadSize = random.nextInt(5) == 0 ? 0.045f + random.nextFloat() * 0.02f
            : 0.015f + random.nextFloat() * 0.013f;
        xd = xa + (random.nextFloat() - 0.5f) * 0.01f;
        yd = ya;
        zd = za + (random.nextFloat() - 0.5f) * 0.01f;
    }

    @Override
    public void tick() {
        super.tick();
        if (lifetime - age < 8)
            quadSize *= 0.75f;
        boolean inGloam = inGloam();
        if (out && inGloam)
            remove();
        out |= !inGloam;
    }

    private boolean inGloam() {
        BlockPos pos = BlockPos.containing(x, y, z);
        FluidState fluid = level.getFluidState(pos);
        return GloamFluid.floats(fluid.getType()) && y - pos.getY() >= GloamFluid.surface(level, pos, fluid);
    }

    /** At full brightness: in the End's light the dark specks are too dark to see. */
    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new GloamRiseParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
