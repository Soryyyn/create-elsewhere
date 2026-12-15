package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.content.fluids.tank.FluidTankRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.GloamFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Gloam hangs from a Fluid Tank's lid and grows downward. Create Fly kept Create's lighter-than-air flag as a stub
 * ({@code boolean top = false; //TODO isLighterThanAir()}); this sets it for Gloam, and draws the hanging Gloam's
 * underside, its surface (Create leaves the bottom face out).
 */
@Mixin(FluidTankRenderer.class)
abstract class FluidTankRendererGloamMixin {
    @ModifyVariable(method = "updateFluidTankState", at = @At("STORE"), ordinal = 0)
    private boolean createElsewhere$gloamFromTop(boolean top, @Local FluidStack fluidStack) {
        return top || GloamFluid.floats(fluidStack.getFluid());
    }

    @ModifyArg(method = "updateFluidTankState", at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/catnip/render/FluidRenderHelper;extractFluidRenderState"), index = 12)
    private boolean createElsewhere$gloamUnderside(boolean renderBottom, @Local FluidStack fluidStack) {
        return renderBottom || GloamFluid.floats(fluidStack.getFluid());
    }
}
