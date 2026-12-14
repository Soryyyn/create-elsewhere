package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.gloam.Cloning;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gloam copies do not breed. */
@Mixin(Animal.class)
public abstract class GloamCopyAnimalMixin {
    @Inject(method = "canFallInLove", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noGloamLove(CallbackInfoReturnable<Boolean> cir) {
        if (Cloning.isCopy((Animal) (Object) this))
            cir.setReturnValue(false);
    }
}
