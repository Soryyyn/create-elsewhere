package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * unstable copies can leave Stabilized Matter with their loot. Not on Fabric's death event: that also fires for a villager a
 * zombie infects, which drops nothing yet, and it comes after Create's Deployer has collected the loot.
 */
@Mixin(LivingEntity.class)
public abstract class UnstableCopyLootMixin {
    @Shadow
    protected abstract boolean shouldDropLoot(ServerLevel level);

    @Inject(method = "dropAllDeathLoot", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;dropEquipment(Lnet/minecraft/server/level/ServerLevel;)V"))
    private void create_elsewhere$coagulate(ServerLevel level, DamageSource source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (Cloning.coagulates(self) && shouldDropLoot(level))
            self.dropFromLootTable(level, source, false, Cloning.COAGULATED_LOOT);
    }
}
