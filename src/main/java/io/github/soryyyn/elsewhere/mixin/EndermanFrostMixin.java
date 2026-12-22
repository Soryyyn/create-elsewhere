package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A projectile wakes a frozen enderman too, though it never gets to the hurt of every mob. */
@Mixin(Enderman.class)
public abstract class EndermanFrostMixin {
    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void create_elsewhere$wake(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        Enderman enderman = (Enderman) (Object) this;
        FrozenMobs.hit(level, enderman);
    }
}
