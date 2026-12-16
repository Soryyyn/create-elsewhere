package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletEdgeBlock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

/** A speck that comes out of a Gloam Gullet's underside with a package. It slows down, and the Gullet pulls it back up. */
public class GloamShedParticle extends SingleQuadParticle {
    private static final int SHRINK_TICKS = 10;

    protected GloamShedParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
        SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        hasPhysics = false;
        gravity = -0.3f;
        friction = 0.9f;
        lifetime = 35 + random.nextInt(15);
        quadSize = 0.025f + random.nextFloat() * 0.025f;
        xd = xa;
        yd = ya;
        zd = za;
    }

    @Override
    public void tick() {
        super.tick();
        Block block = level.getBlockState(BlockPos.containing(x, y, z)).getBlock();
        if (block instanceof GloamGulletBlock || block instanceof GloamGulletEdgeBlock)
            remove();
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * Mth.clamp((lifetime - age - partialTick) / SHRINK_TICKS, 0, 1);
    }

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
            return new GloamShedParticle(level, x, y, z, xa, ya, za, sprites);
        }
    }
}
