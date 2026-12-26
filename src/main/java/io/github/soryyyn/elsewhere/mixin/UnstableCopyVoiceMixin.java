package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Unstable copies make their mob's sounds, only lower: its voice, its steps, whatever it plays itself. */
@Mixin(Entity.class)
public abstract class UnstableCopyVoiceMixin {
    @ModifyVariable(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float create_elsewhere$lower(float pitch) {
        return Cloning.isCopy((Entity) (Object) this) ? pitch * Cloning.COPY_PITCH : pitch;
    }
}
