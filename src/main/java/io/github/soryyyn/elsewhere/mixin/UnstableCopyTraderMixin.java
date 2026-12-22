package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** unstable copies do not trade. */
@Mixin({Villager.class, WanderingTrader.class})
public abstract class UnstableCopyTraderMixin {
    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noUnstableMatterTrades(Player player, InteractionHand hand,
        CallbackInfoReturnable<InteractionResult> cir) {
        if (Cloning.isCopy((Entity) (Object) this))
            cir.setReturnValue(InteractionResult.PASS);
    }
}
