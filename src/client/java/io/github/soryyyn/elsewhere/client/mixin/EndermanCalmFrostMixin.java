package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A frozen enderman's mouth stays shut and it doesn't shake, whatever draws it. The server goes on knowing that it is angry. */
@Mixin(Enderman.class)
public abstract class EndermanCalmFrostMixin {
    @ModifyReturnValue(method = "isCreepy", at = @At("RETURN"))
    private boolean create_elsewhere$calm(boolean creepy) {
        Enderman enderman = (Enderman) (Object) this;
        return creepy && !(enderman.level().isClientSide() && FrozenMobs.isFrozen(enderman));
    }
}
