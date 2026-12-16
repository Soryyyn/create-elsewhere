package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Gloam Gullet takes a package that a Weighted Ejector throws at it out of the air. */
@Mixin(EjectorItemEntity.class)
public abstract class EjectorItemEntityGulletMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$fallIntoGullet(CallbackInfo ci) {
        EjectorItemEntity thrown = (EjectorItemEntity) (Object) this;
        // an ejector's package counts as alive only once it has landed
        if (!thrown.isAlive() && GloamGulletBlockEntity.catchThrown(thrown))
            ci.cancel();
    }
}
