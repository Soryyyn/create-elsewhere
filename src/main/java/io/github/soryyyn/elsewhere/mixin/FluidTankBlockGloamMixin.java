package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.fluids.tank.FluidTankBlock;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import io.github.soryyyn.elsewhere.fluid.GloamFluid;
import net.minecraft.core.particles.BlockParticleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The splash when a bucket is emptied into (or filled from) a tank of Gloam shows at the Gloam's surface, which hangs
 * from the lid: Create puts it at {@code y + level * (height - 0.5) + 0.25}, this mirrors it to
 * {@code y + (1 - level) * (height - 0.5) + 0.25}. (Create Fly left Create's lighter-than-air check out as
 * {@code if (false)}.)
 */
@Mixin(FluidTankBlock.class)
abstract class FluidTankBlockGloamMixin {
    @ModifyArg(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;<init>(DDD)V"), index = 1)
    private double createElsewhere$gloamSplashAtItsSurface(double y,
        @Local BlockParticleOption particle, @Local(ordinal = 1) FluidTankBlockEntity controller) {
        if (!GloamFluid.floats(particle.getState().getFluidState().getType()))
            return y;
        double base = controller.getBlockPos().getY();
        return 2 * base + controller.getHeight() - y;
    }
}
