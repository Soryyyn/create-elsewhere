package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soryyyn.elsewhere.depths.Depths;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The End goes further down, but the void still kills where it always did. */
@Mixin(Entity.class)
public abstract class EntityDepthsMixin {
    @ModifyExpressionValue(method = "checkBelowWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getMinY()I"))
    private int create_elsewhere$killFromTheOldBottom(int bottom) {
        return Depths.deadlyBottom((Entity) (Object) this);
    }
}
