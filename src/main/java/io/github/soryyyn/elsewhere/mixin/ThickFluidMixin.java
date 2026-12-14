package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.honey.ThickFluids;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swimming in Molten Wax is slow, and it slows you ({@link ThickFluids}). */
@Mixin(LivingEntity.class)
public class ThickFluidMixin {
    @Inject(method = "travelInFluid", at = @At("TAIL"))
    private void createElsewhere$thickDrag(Vec3 input, CallbackInfo ci) {
        ThickFluids.drag((LivingEntity) (Object) this);
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void createElsewhere$thickSlowness(CallbackInfo ci) {
        ThickFluids.slow((LivingEntity) (Object) this);
    }
}
