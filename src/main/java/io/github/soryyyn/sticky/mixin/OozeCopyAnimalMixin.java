package io.github.soryyyn.sticky.mixin;

import io.github.soryyyn.sticky.ooze.Cloning;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ooze copies do not breed. */
@Mixin(Animal.class)
public abstract class OozeCopyAnimalMixin {
    @Inject(method = "canFallInLove", at = @At("HEAD"), cancellable = true)
    private void create_sticky$noOozeLove(CallbackInfoReturnable<Boolean> cir) {
        if (Cloning.isCopy((Animal) (Object) this))
            cir.setReturnValue(false);
    }
}
