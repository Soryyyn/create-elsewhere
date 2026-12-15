package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Gloam Rift takes a package that a Weighted Ejector throws at it out of the air. */
@Mixin(EjectorItemEntity.class)
public abstract class EjectorItemEntityRiftMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$fallIntoRift(CallbackInfo ci) {
        EjectorItemEntity thrown = (EjectorItemEntity) (Object) this;
        // an ejector's package counts as alive only once it has landed
        if (!thrown.isAlive() && GloamRiftBlockEntity.catchThrown(thrown))
            ci.cancel();
    }
}
