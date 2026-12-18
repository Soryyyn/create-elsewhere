package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import io.github.soryyyn.elsewhere.client.ruins.RuinsSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the sky of the Ruins over the End's, on the same cube. */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererRuinsMixin {
    @Shadow
    @Final
    private GpuBuffer endSkyBuffer;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void create_elsewhere$extractRuins(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state,
        CallbackInfo ci) {
        RuinsSky.extract(camera, partialTicks);
    }

    @Inject(method = "renderEndSky", at = @At("TAIL"))
    private void create_elsewhere$renderRuins(RenderPass renderPass, CallbackInfo ci) {
        if (!RuinsSky.isSeen())
            return;
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer indexBuffer = indices.getBuffer(36);
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(RuinsSky.PIPELINE));
        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", RuinsSky.transforms());
        renderPass.setVertexBuffer(0, endSkyBuffer.slice());
        renderPass.setIndexBuffer(indexBuffer, indices.type());
        renderPass.drawIndexed(36, 1, 0, 0, 0);
    }
}
