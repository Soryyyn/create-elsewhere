package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.contraptions.Contraption;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pulley that is moved itself takes all of its rope along. */
@Mixin(Contraption.class)
public abstract class ContraptionRopeMixin {
    @ModifyExpressionValue(method = "movePulley", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private int create_elsewhere$longest(int limit, @Local(argsOnly = true) Level level) {
        return CrystalRopeItem.longest(level, limit);
    }
}
