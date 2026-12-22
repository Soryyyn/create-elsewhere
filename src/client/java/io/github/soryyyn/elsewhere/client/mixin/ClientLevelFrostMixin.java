package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A frozen mob grows no older, for what idles in a model goes by its age, and it makes no particles. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelFrostMixin {
    @Unique
    private boolean create_elsewhere$ticksFrozen;

    @WrapOperation(method = {"tickNonPassenger", "tickPassenger"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;commonTick()V"))
    private void create_elsewhere$holdAge(Entity entity, Operation<Void> original) {
        int age = entity.tickCount;
        original.call(entity);
        // at 0 the game takes it for one that has just come
        if (age > 0 && FrozenMobs.isFrozen(entity))
            entity.tickCount = age;
    }

    @WrapOperation(method = "tickNonPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V"))
    private void create_elsewhere$tick(Entity entity, Operation<Void> original) {
        create_elsewhere$ticksFrozen = FrozenMobs.isFrozen(entity);
        original.call(entity);
        create_elsewhere$ticksFrozen = false;
    }

    @WrapOperation(method = "tickPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;rideTick()V"))
    private void create_elsewhere$rideTick(Entity entity, Operation<Void> original) {
        create_elsewhere$ticksFrozen = FrozenMobs.isFrozen(entity);
        original.call(entity);
        create_elsewhere$ticksFrozen = false;
    }

    @Inject(method = "doAddParticle", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noParticles(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, double xd, double yd, double zd,
        CallbackInfo ci) {
        if (create_elsewhere$ticksFrozen)
            ci.cancel();
    }
}
