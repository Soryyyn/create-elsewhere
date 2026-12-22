package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the void's mist together with what is solid. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMistMixin {
    @Shadow
    @Final
    private LevelRenderState levelRenderState;
    @Shadow
    @Final
    private OptionsRenderState optionsRenderState;

    @Inject(method = "prepareTranslucents", at = @At("HEAD"))
    private void create_elsewhere$prepareMist(CallbackInfo ci) {
        VoidMist.prepare(levelRenderState, optionsRenderState.renderDistance * 16);
    }

    @Inject(method = "executeSolid", at = @At("HEAD"))
    private void create_elsewhere$hills(ChunkSectionsToRender chunks, FeatureRenderDispatcher.PreparedFrame frame, RenderPass pass, CallbackInfo ci) {
        VoidMist.draw(pass, false);
    }

    @Inject(method = "executeSolid", at = @At("TAIL"))
    private void create_elsewhere$wisps(ChunkSectionsToRender chunks, FeatureRenderDispatcher.PreparedFrame frame, RenderPass pass, CallbackInfo ci) {
        VoidMist.draw(pass, true);
    }
}
