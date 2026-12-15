package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.content.fluids.spout.SpoutRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.GloamFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A Spout draws its Gloam at the top: Create Fly's stubbed lighter-than-air flag, set for Gloam. */
@Mixin(SpoutRenderer.class)
abstract class SpoutRendererGloamMixin {
    @ModifyVariable(method = "extractRenderState", at = @At("STORE"), ordinal = 0)
    private boolean createElsewhere$gloamFromTop(boolean top, @Local FluidStack fluidStack) {
        return top || GloamFluid.floats(fluidStack.getFluid());
    }
}
