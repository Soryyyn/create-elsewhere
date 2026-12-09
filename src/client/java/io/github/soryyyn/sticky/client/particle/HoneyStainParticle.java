package io.github.soryyyn.sticky.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;

/**
 * A stain of honey flat on a block's face, where a Mechanical Bee melted through it: it splats out, stays a while and
 * fades. Sent with the face's outward normal as its speed, as long as the stain is wide (1: a block's width).
 */
public class HoneyStainParticle extends SingleQuadParticle {
    private static final int FADE_TICKS = 40, SPREAD_TICKS = 3;
    private final Quaternionf rotation;
    private final float size;

    protected HoneyStainParticle(ClientLevel level, double x, double y, double z, double nx, double ny, double nz,
        SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        Direction face = Direction.getApproximateNearest(nx, ny, nz);
        // just off the face, so it doesn't flicker into it
        setPos(x + face.getStepX() * 0.012, y + face.getStepY() * 0.012, z + face.getStepZ() * 0.012);
        xo = this.x;
        yo = this.y;
        zo = this.z;
        size = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) * 0.5f;
        // the quad lies in the face, turned any way round
        rotation = new Quaternionf(face.getRotation()).mul(new Quaternionf().rotateX(-Mth.HALF_PI))
            .rotateZ(random.nextFloat() * Mth.TWO_PI);
        hasPhysics = false;
        gravity = 0;
        xd = 0;
        yd = 0;
        zd = 0;
        lifetime = 200 + random.nextInt(60);
        float shade = 0.88f + random.nextFloat() * 0.12f;
        setColor(shade, shade * (0.94f + random.nextFloat() * 0.06f), shade * 0.92f);
    }

    @Override
    public void tick() {
        super.tick();
        int left = lifetime - age;
        setAlpha(left < FADE_TICKS ? left / (float) FADE_TICKS : 1);
    }

    @Override
    public float getQuadSize(float partial) {
        float spread = Math.min(1, (age + partial) / SPREAD_TICKS);
        return size * (0.5f + 0.5f * spread);
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partial) {
        extractRotatedQuad(state, camera, rotation, partial);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double nx, double ny, double nz, RandomSource random) {
            return new HoneyStainParticle(level, x, y, z, nx, ny, nz, sprites);
        }
    }
}
