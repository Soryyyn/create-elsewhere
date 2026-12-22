package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.contraptions.Contraption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Create never takes a block out of a moving contraption, so it keeps the list of those that can hit something, and crashes on one that is gone. */
@Mixin(Contraption.class)
public abstract class ContraptionCollidersMixin {
    @Inject(method = "invalidateColliders", at = @At("TAIL"))
    private void create_elsewhere$forgetThoseThatHit(CallbackInfo ci) {
        if (this instanceof TranslatingContraptionAccessor moves)
            moves.create_elsewhere$setCachedColliders(null);
    }
}
