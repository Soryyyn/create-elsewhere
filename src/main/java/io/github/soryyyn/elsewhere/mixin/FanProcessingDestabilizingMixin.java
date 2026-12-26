package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.kinetics.fan.processing.FanProcessing;
import com.zurrtum.create.content.kinetics.fan.processing.FanProcessingType;
import io.github.soryyyn.elsewhere.unstablematter.Destabilizing;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create doesn't tell a fan processing which loose item it changes. */
@Mixin(value = FanProcessing.class, remap = false)
public abstract class FanProcessingDestabilizingMixin {
    @Inject(method = "applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/zurrtum/create/content/kinetics/fan/processing/FanProcessingType;)Z",
        at = @At("RETURN"))
    private static void create_elsewhere$rises(ItemEntity item, FanProcessingType type, CallbackInfoReturnable<Boolean> changed) {
        if (changed.getReturnValue() && type == Destabilizing.TYPE)
            Destabilizing.rise(item);
    }
}
