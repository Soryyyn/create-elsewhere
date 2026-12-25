package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Vacuum Canister hangs in the middle of an item frame. Its "fixed" display, which frames share with belts, makes it stand on those. */
@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererCanisterMixin {
    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;updateForNonLiving(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/Entity;)V"))
    private void create_elsewhere$inTheMiddle(ItemModelResolver resolver, ItemStackRenderState output, ItemStack stack, ItemDisplayContext context,
        Entity frame, Operation<Void> original) {
        original.call(resolver, output, stack, stack.getItem() instanceof VacuumCanisterItem ? ItemDisplayContext.NONE : context, frame);
    }
}
