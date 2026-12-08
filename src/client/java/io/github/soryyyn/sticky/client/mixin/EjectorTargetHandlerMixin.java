package io.github.soryyyn.sticky.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.content.logistics.depot.EjectorTargetHandler;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create picks a Weighted Ejector's target while the player holds one: a held Slime Rebounder picks its target the
 * same way (sneak-click the target, then place it), with the same outline and range check.
 */
@Mixin(EjectorTargetHandler.class)
public class EjectorTargetHandlerMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z", ordinal = 0))
    private static boolean createSticky$rebounderPicksTargets(ItemStack held, Object item, Operation<Boolean> original) {
        return original.call(held, item) || item == AllItems.WEIGHTED_EJECTOR && held.is(StickyItems.SLIME_REBOUNDER);
    }
}
