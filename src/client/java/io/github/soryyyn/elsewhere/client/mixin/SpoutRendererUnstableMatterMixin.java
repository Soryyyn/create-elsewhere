package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.content.fluids.spout.SpoutRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.UnstableMatterFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A Spout draws its Unstable Matter at the top: Create Fly's stubbed lighter-than-air flag, set for Unstable Matter. */
@Mixin(SpoutRenderer.class)
abstract class SpoutRendererUnstableMatterMixin {
    @ModifyVariable(method = "extractRenderState", at = @At("STORE"), ordinal = 0)
    private boolean createElsewhere$unstableMatterFromTop(boolean top, @Local FluidStack fluidStack) {
        return top || UnstableMatterFluid.floats(fluidStack.getFluid());
    }
}
