package io.github.soryyyn.sticky.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.content.kinetics.belt.item.BeltConnectorHandler;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Holding a Sticky Belt after clicking the first shaft shows the belt's path, as a belt connector does. */
@Mixin(BeltConnectorHandler.class)
public abstract class BeltConnectorHandlerMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean create_sticky$previewStickyBelt(ItemStack held, Object item, Operation<Boolean> original) {
        return original.call(held, item) || item == AllItems.BELT_CONNECTOR && held.is(StickyItems.STICKY_BELT);
    }
}
