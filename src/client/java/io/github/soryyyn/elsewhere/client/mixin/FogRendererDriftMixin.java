package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import io.github.soryyyn.elsewhere.client.drift.UnstableMatterView;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The fog in the void's mist and inside a Block of Unstable Matter. */
@Mixin(FogRenderer.class)
abstract class FogRendererDriftMixin {
    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private FogData create_elsewhere$unstableMatterFog(FogData fog, Camera camera, int renderDistanceInChunks) {
        VoidMist.closeIn(fog, camera.position(), renderDistanceInChunks * 16);
        UnstableMatterView.apply(fog, camera.position(), renderDistanceInChunks * 16);
        return fog;
    }
}
