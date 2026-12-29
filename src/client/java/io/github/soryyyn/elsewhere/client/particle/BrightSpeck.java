package io.github.soryyyn.elsewhere.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** A plain square speck that is bright in the dark, and smaller the closer it is to the eye: right before it, it would be a big plain square. */
public abstract class BrightSpeck extends SingleQuadParticle {
    protected float nearness = 1;

    protected BrightSpeck(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        hasPhysics = false;
    }

    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        nearness = Mth.clamp(Mth.sqrt(x * x + y * y + z * z) / 3, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }
}
