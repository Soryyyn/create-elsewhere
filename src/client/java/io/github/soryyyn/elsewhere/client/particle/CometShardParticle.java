package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

/** A chunk of the crystal a comet was. It is thrown far, glows, and lies on the ground for a moment. */
public class CometShardParticle extends TerrainParticle {
    private static final int SHRINKS = 12;
    private float nearness = 1;

    protected CometShardParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, BlockState crystal) {
        super(level, x, y, z, 0, 0, 0, crystal);
        setColor(1, 1, 1);
        setParticleSpeed(xa, Math.abs(ya) + 0.12, za);
        quadSize = 0.07f + random.nextFloat() * 0.13f;
        lifetime = 30 + random.nextInt(35);
        gravity = 0.9f;
    }

    /** Smaller the closer it is to the eye: right before it, it would be a big plain square. */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        nearness = Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - 1) / 5, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * nearness * Mth.clamp((lifetime - age - partialTick) / SHRINKS, 0, 1);
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    public static class Provider implements ParticleProvider<BlockParticleOption> {
        @Override
        public Particle createParticle(BlockParticleOption options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new CometShardParticle(level, x, y, z, xa, ya, za, options.getState());
        }
    }
}
