package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** unstable copies give a quarter of the experience. */
@Mixin(LivingEntity.class)
public abstract class UnstableCopyExperienceMixin {
    @Inject(method = "getExperienceReward", at = @At("RETURN"), cancellable = true)
    private void create_elsewhere$unstableMatterExperience(ServerLevel level, @Nullable Entity killer,
        CallbackInfoReturnable<Integer> cir) {
        if (Cloning.isCopy((LivingEntity) (Object) this))
            cir.setReturnValue(cir.getReturnValue() / 4);
    }
}
