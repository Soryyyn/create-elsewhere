package io.github.soryyyn.elsewhere.client.ruins;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.ruins.TheRuins;
import net.minecraft.client.Camera;
import org.joml.Vector4f;

/** The sky of the Ruins: it fades in over the End's as the camera comes into the biome (SkyRendererRuinsMixin). */
public final class RuinsSky {
    public static final RenderPipeline PIPELINE = RuinsRenderTypes.SKY;
    /** How much of it there is, from 0 to 1. */
    private static float strength;

    private RuinsSky() {
    }

    public static void extract(Camera camera, float partialTick) {
        strength = camera.attributeProbe().getValue(TheRuins.SKY, partialTick);
    }

    public static boolean isSeen() {
        return strength > 0.004f;
    }

    public static GpuBufferSlice transforms() {
        return RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(),
            new Vector4f(1, 1, 1, strength));
    }
}
