package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.elsewhere.client.drift.UnstableMatterView;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The dark over the view inside a Block of Unstable Matter. Not on the HUD, so that it stays when the HUD is hidden. */
@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererDriftMixin {
    @Inject(method = "submit", at = @At("HEAD"))
    private void create_elsewhere$darken(float partialTicks, SubmitNodeCollector collector, PlayerRenderState player,
        CameraRenderState camera, boolean hideGui, CallbackInfo ci) {
        UnstableMatterView.darken(new PoseStack(), collector);
    }
}
