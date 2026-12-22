package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class ServerLevelDriftMixin {
    @WrapOperation(method = "tickNonPassenger",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V"))
    private void create_elsewhere$drift(Entity entity, Operation<Void> original) {
        UnstableMatterDrift.tick(entity, () -> original.call(entity));
    }
}
