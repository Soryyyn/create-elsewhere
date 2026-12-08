package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.kinetics.KineticNetwork;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.grease.Grease;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A greased machine puts less stress on its network. */
@Mixin(KineticNetwork.class)
public abstract class KineticNetworkGreaseMixin {
    @Inject(method = "getActualStressOf", at = @At("RETURN"), cancellable = true)
    private void create_sticky$greasedStress(KineticBlockEntity machine, CallbackInfoReturnable<Float> cir) {
        float factor = Grease.stressFactor(machine);
        if (factor != 1)
            cir.setReturnValue(cir.getReturnValueF() * factor);
    }
}
