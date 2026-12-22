package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.client.depths.VoidSky;
import io.github.soryyyn.elsewhere.client.depths.weather.WeatherSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the stars of the void over the End's sky, and its weather over both, on the same cube. */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererDepthsMixin {
    @Shadow
    @Final
    private GpuBuffer endSkyBuffer;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void create_elsewhere$extractVoid(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
        VoidSky.extract(camera.position().y);
        WeatherSky.extract(level, camera.position(), partialTicks);
    }

    @Inject(method = "renderEndSky", at = @At("TAIL"))
    private void create_elsewhere$renderVoid(RenderPass renderPass, CallbackInfo ci) {
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer indexBuffer = indices.getBuffer(36);
        create_elsewhere$draw(renderPass, VoidSky.PIPELINE, VoidSky.transforms(), indices, indexBuffer);
        if (WeatherSky.isThere())
            create_elsewhere$draw(renderPass, WeatherSky.PIPELINE, WeatherSky.transforms(), indices, indexBuffer);
    }

    @Unique
    private void create_elsewhere$draw(RenderPass renderPass, RenderPipeline pipeline, GpuBufferSlice transforms, RenderSystem.AutoStorageIndexBuffer indices, GpuBuffer indexBuffer) {
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", transforms);
        renderPass.setVertexBuffer(0, endSkyBuffer.slice());
        renderPass.setIndexBuffer(indexBuffer, indices.type());
        renderPass.drawIndexed(36, 1, 0, 0, 0);
    }
}
