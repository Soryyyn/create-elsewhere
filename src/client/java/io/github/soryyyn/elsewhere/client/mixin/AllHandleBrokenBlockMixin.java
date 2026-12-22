package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.AllHandle;
import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.infrastructure.packet.s2c.ContraptionBlockChangedPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Create never takes a block out of a moving contraption. Without this the head of a drill that broke off would stay in the air. */
@Mixin(AllHandle.class)
public abstract class AllHandleBrokenBlockMixin {
    @Inject(method = "onContraptionBlockChanged", at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/content/contraptions/render/ClientContraption;resetClientContraption(Lcom/zurrtum/create/content/contraptions/Contraption;)V"))
    private void create_elsewhere$takeItsActor(CallbackInfo ci, @Local(argsOnly = true) ContraptionBlockChangedPacket packet, @Local Contraption contraption) {
        if (packet.newState().isAir())
            contraption.getActors().removeIf(actor -> actor.left.pos().equals(packet.localPos()));
    }
}
