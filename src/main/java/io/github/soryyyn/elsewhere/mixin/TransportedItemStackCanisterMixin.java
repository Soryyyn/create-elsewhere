package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create turns what lies on a belt or Depot by any angle and moves it to a side, but a Vacuum Canister is so wide that it would hang over the edge. */
@Mixin(TransportedItemStack.class)
public class TransportedItemStackCanisterMixin {
    @ModifyExpressionValue(method = "<init>(Lnet/minecraft/world/item/ItemStack;)V", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltHelper;isItemUpright(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean create_elsewhere$standsStraight(boolean straight, ItemStack stack) {
        return straight || stack.is(PressureBlocks.VACUUM_CANISTER.asItem());
    }
}
