package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gliding into a wall inside a Block of Unstable Matter bounces, so it doesn't hurt. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDriftMixin {
    @Inject(method = "handleFallFlyingCollisions", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$bounceUnhurt(CallbackInfo ci) {
        if (UnstableMatterDrift.isDrifting((LivingEntity) (Object) this))
            ci.cancel();
    }
}
