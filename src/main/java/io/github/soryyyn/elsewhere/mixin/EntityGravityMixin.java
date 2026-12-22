package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.lost.Gravity;
import io.github.soryyyn.elsewhere.lost.Likeness;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Things weigh more or less in front of a Gravity Inverter, and nothing while their doll hangs. */
@Mixin(Entity.class)
public abstract class EntityGravityMixin {
    @ModifyReturnValue(method = "getGravity", at = @At("RETURN"))
    private double create_elsewhere$weigh(double gravity) {
        Entity entity = (Entity) (Object) this;
        return gravity == 0 || Likeness.holds(entity) ? 0 : gravity * Gravity.weight(entity);
    }
}
