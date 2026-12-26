package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.unstablematter.Destabilizing;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Changed by Bulk Destabilizing, it falls upward for a while. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityDestabilizingMixin {
    @ModifyReturnValue(method = "getDefaultGravity", at = @At("RETURN"))
    private double create_elsewhere$fallsUp(double gravity) {
        return Destabilizing.rises((ItemEntity) (Object) this) ? -gravity * ElsewhereConfig.DESTABILIZED_LIFT : gravity;
    }
}
