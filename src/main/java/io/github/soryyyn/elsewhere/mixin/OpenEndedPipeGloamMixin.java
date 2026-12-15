package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.fluids.OpenEndedPipe;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.GloamFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pipe pours Gloam out in the Nether too: Create, like a bucket, turns anything tagged water to steam there. */
@Mixin(OpenEndedPipe.class)
abstract class OpenEndedPipeGloamMixin {
    @ModifyExpressionValue(method = "provideFluidToSpace", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/foundation/fluid/FluidHelper;isTag(Lcom/zurrtum/create/infrastructure/fluids/FluidStack;Lnet/minecraft/tags/TagKey;)Z"))
    private boolean createElsewhere$gloamDoesNotEvaporate(boolean evaporates, @Local(argsOnly = true) FluidStack fluid) {
        return evaporates && !GloamFluid.floats(fluid.getFluid());
    }
}
