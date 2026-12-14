package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.fluids.transfer.FluidDrainingBehaviour;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A Hose Pulley pumps a body of Gloam forever from {@link ElsewhereFluids#GLOAM_BOTTOMLESS_BLOCKS} blocks on, not
 * from Create's server threshold (10000 by default), which no Gloam pool in the End reaches. Create still decides
 * whether Gloam may be bottomless at all (bottomlessFluidMode, the {@code create:bottomless/allow} tag) and a
 * threshold of -1 still turns it off.
 */
@Mixin(FluidDrainingBehaviour.class)
public abstract class GloamBottomlessMixin {
    @Shadow
    @Nullable Fluid fluid;

    @ModifyVariable(method = {"continueSearch", "continueValidation"}, at = @At("STORE"), ordinal = 0)
    private int create_elsewhere$gloamThreshold(int maxBlocks) {
        if (maxBlocks < 0 || fluid == null || !fluid.isSame(ElsewhereFluids.GLOAM))
            return maxBlocks;
        return Math.min(maxBlocks, ElsewhereFluids.GLOAM_BOTTOMLESS_BLOCKS);
    }
}
