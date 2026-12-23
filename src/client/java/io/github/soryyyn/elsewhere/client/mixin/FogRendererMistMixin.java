package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The fog in the void's mist. */
@Mixin(FogRenderer.class)
abstract class FogRendererMistMixin {
    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private FogData create_elsewhere$mistFog(FogData fog, Camera camera, int renderDistanceInChunks) {
        VoidMist.closeIn(fog, camera.position(), renderDistanceInChunks * 16);
        return fog;
    }
}
