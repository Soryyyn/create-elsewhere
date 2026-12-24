package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.depths.VoidResistance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Void Resistance runs out faster the deeper one is. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityVoidResistanceMixin {
    @Inject(method = "tickEffects", at = @At("HEAD"))
    private void create_elsewhere$runOutFaster(CallbackInfo ci) {
        VoidResistance.tick((LivingEntity) (Object) this);
    }
}
