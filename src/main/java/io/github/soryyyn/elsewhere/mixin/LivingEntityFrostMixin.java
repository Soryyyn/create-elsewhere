package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import io.github.soryyyn.elsewhere.depths.weather.Weathers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A mob slows down as the ice grows over it and stands still once it is frozen, also one that steers itself through the air. Who hits it wakes it. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityFrostMixin {
    @ModifyReturnValue(method = "getSpeed", at = @At("RETURN"))
    private float create_elsewhere$freezes(float speed) {
        return speed * (1 - FrozenMobs.ice((LivingEntity) (Object) this, 0));
    }

    @ModifyExpressionValue(method = "travelInAir", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getFriction()F"))
    private float create_elsewhere$slips(float friction) {
        return Weathers.friction(((LivingEntity) (Object) this).level(), friction);
    }

    @ModifyReturnValue(method = "isImmobile", at = @At("RETURN"))
    private boolean create_elsewhere$isFrozen(boolean immobile) {
        return immobile || FrozenMobs.isFrozen((LivingEntity) (Object) this);
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void create_elsewhere$holds(CallbackInfo ci) {
        LivingEntity mob = (LivingEntity) (Object) this;
        if (FrozenMobs.isFrozen(mob))
            mob.setDeltaMovement(new Vec3(0, mob.isNoGravity() ? 0 : mob.getDeltaMovement().y, 0));
    }

    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void create_elsewhere$wake(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity mob = (LivingEntity) (Object) this;
        FrozenMobs.hit(level, mob);
    }
}
