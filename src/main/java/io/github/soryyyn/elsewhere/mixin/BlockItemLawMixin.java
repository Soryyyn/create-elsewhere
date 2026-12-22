package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.soryyyn.elsewhere.lost.IdleHands;
import io.github.soryyyn.elsewhere.lost.Sleeper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blocks placed in a dream cost nothing, and idle hands learn from blocks that a player places. */
@Mixin(BlockItem.class)
public abstract class BlockItemLawMixin {
    @WrapWithCondition(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V"))
    private boolean create_elsewhere$dreamtIsFree(ItemStack stack, int amount, LivingEntity owner, BlockPlaceContext context) {
        return !Sleeper.dreams(context.getLevel(), context.getClickedPos());
    }

    @Inject(method = "place", at = @At("RETURN"))
    private void create_elsewhere$handsLearn(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (cir.getReturnValue().consumesAction() && context.getLevel() instanceof ServerLevel level && context.getPlayer() != null)
            IdleHands.placed(level, context.getPlayer(), context.getClickedPos());
    }
}
