package io.github.soryyyn.sticky.mixin;

import io.github.soryyyn.sticky.honey.Pollen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shears on a bee full of nectar take its pollen (also from a deployer, which uses items on mobs the same way). */
@Mixin(Bee.class)
public abstract class BeeShearingMixin {
    @Shadow
    private void setHasNectar(boolean hasNectar) {
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void create_sticky$shearPollen(Player player, InteractionHand hand,
        CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = Pollen.shear((Bee) (Object) this, player, hand, this::setHasNectar);
        if (result != null)
            cir.setReturnValue(result);
    }
}
