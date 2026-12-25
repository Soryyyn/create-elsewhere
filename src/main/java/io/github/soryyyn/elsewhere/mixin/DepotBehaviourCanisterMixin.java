package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.depot.DepotBehaviour;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create turns what slides onto a Depot a little on its way. A Vacuum Canister stays straight, as on belts. */
@Mixin(DepotBehaviour.class)
public class DepotBehaviourCanisterMixin {
    @ModifyExpressionValue(method = "tick(Lcom/zurrtum/create/content/kinetics/belt/transport/TransportedItemStack;)Z", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltHelper;isItemUpright(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean create_elsewhere$staysStraight(boolean straight, TransportedItemStack held) {
        return straight || held.stack.is(PressureBlocks.VACUUM_CANISTER.asItem());
    }
}
