package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.client.drift.GloamView;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The fog inside a Block of Gloam. */
@Mixin(FogRenderer.class)
abstract class FogRendererDriftMixin {
    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private FogData create_elsewhere$gloamFog(FogData fog, Camera camera, int renderDistanceInChunks) {
        GloamView.apply(fog, camera.position(), renderDistanceInChunks * 16);
        return fog;
    }
}
