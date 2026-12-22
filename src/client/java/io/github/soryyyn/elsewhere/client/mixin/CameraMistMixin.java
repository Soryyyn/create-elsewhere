package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.depths.MistFrustum;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMistMixin {
    @Shadow
    private Frustum cullFrustum;

    @Inject(method = "prepareCullFrustum", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;prepare(DDD)V", shift = At.Shift.AFTER))
    private void elsewhere$seeToTheMist(Matrix4fc view, Matrix4f projection, Vec3 eye, CallbackInfo ci) {
        ((MistFrustum) cullFrustum).elsewhere$see(VoidMist.sightFrom(eye));
    }
}
