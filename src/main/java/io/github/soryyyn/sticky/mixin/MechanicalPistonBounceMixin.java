package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.contraptions.piston.MechanicalPistonBlockEntity;
import io.github.soryyyn.sticky.bumper.Bouncing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The piston works out its own speed: bounced back, it goes the other way too (see LinearActuatorBounceMixin). */
@Mixin(MechanicalPistonBlockEntity.class)
public abstract class MechanicalPistonBounceMixin {
    @ModifyArg(method = "getMovementSpeed", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/Mth;clamp(FFF)F", ordinal = 0), index = 0)
    private float create_sticky$goBack(float speed) {
        return ((Bouncing) this).create_sticky$bounce() == Bouncing.BACK ? -speed : speed;
    }
}
