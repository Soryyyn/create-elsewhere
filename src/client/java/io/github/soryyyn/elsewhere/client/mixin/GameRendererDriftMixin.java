package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.drift.UnstableMatterView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inside a Block of Unstable Matter there is no sky: sun, moon and stars are drawn without fog, so they would shine through. */
@Mixin(GameRenderer.class)
abstract class GameRendererDriftMixin {
    @Shadow
    @Final
    private GameRenderState gameRenderState;

    @Inject(method = "extractCamera", at = @At("TAIL"))
    private void create_elsewhere$hideSky(DeltaTracker deltaTracker, float worldPartialTicks, CallbackInfo ci) {
        // only the sky looks at this, and draws nothing in powder snow
        if (UnstableMatterView.hidesSky())
            gameRenderState.levelRenderState.cameraRenderState.fogType = FogType.POWDER_SNOW;
    }
}
