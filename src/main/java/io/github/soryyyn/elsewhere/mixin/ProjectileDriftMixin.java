package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Projectiles bounce off what is solid inside a Block of Unstable Matter, instead of hitting it. */
@Mixin(Projectile.class)
public abstract class ProjectileDriftMixin {
    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$bounce(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        if (hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK
            && UnstableMatterDrift.bounceOff((Projectile) (Object) this, block))
            cir.setReturnValue(ProjectileDeflection.NONE);
    }

    @Inject(method = "deflect(Lnet/minecraft/world/entity/projectile/ProjectileDeflection;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/EntityReference;ZLnet/minecraft/world/phys/Vec3;)Z", at = @At("RETURN"))
    private void create_elsewhere$turnAround(CallbackInfoReturnable<Boolean> cir) {
        UnstableMatterDrift.deflected((Projectile) (Object) this);
    }
}
