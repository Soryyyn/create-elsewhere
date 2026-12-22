package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.fluid.UnstableMatterFluid;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Unstable Matter coming out of the underside of a pool and going back in: one particle that draws a whole shape of dark violet
 * squares. It stands still where it is; only the shape moves. It is gone when the pool is.
 */
abstract class UnstableMatterShapeParticle extends SingleQuadParticle {
    private final TextureAtlasSprite dark;
    private final TextureAtlasSprite violet;
    private final BlockPos pool;
    /** Where it comes out. */
    protected final Vec3 root;

    /** {@code center}: from the root to the middle of the shape, which has to be in view for it to be drawn. */
    UnstableMatterShapeParticle(ClientLevel level, Vec3 root, Vec3 center, int lifetime, SpriteSet sprites) {
        super(level, root.x + center.x, root.y + center.y, root.z + center.z, sprites.first());
        this.root = root;
        this.lifetime = lifetime;
        dark = sprites.get(0, 1);
        violet = sprites.get(1, 1);
        pool = BlockPos.containing(root.x, root.y + 0.01, root.z);
    }

    /** Draws the shape {@code time} ticks after it began. */
    protected abstract void shape(float time, Squares squares);

    @FunctionalInterface
    protected interface Squares {
        /** A square {@code size} blocks from its middle to its edge, away from the root by x, y, z. */
        void add(double x, double y, double z, float size, boolean dark);
    }

    @Override
    public void tick() {
        if (age++ >= lifetime || !UnstableMatterFluid.floats(level.getFluidState(pool).getType()))
            remove();
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        Quaternionf rotation = new Quaternionf();
        getFacingCameraMode().setRotation(rotation, camera, partialTick);
        Vec3 from = root.subtract(camera.position());
        shape(Math.max(0, age - 1 + partialTick), (x, y, z, size, isDark) -> {
            setSprite(isDark ? dark : violet);
            quadSize = size;
            extractRotatedQuad(state, rotation, (float) (from.x + x), (float) (from.y + y), (float) (from.z + z),
                partialTick);
        });
    }

    /** At full brightness, as {@link UnstableMatterRiseParticle}. */
    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }
}
