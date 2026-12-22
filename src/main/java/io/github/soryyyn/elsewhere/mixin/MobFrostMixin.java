package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A frozen mob makes no sound. */
@Mixin(Mob.class)
public abstract class MobFrostMixin {
    @Inject(method = "playAmbientSound", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$isSilent(CallbackInfo ci) {
        if (FrozenMobs.isFrozen((Mob) (Object) this))
            ci.cancel();
    }
}
