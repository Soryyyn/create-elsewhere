package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soryyyn.elsewhere.fluid.GloamFluid;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Gloam bucket empties in the Nether too. Gloam is tagged water (so it swims like it), and vanilla turns anything
 * tagged water to steam where water evaporates.
 */
@Mixin(BucketItem.class)
abstract class BucketItemGloamMixin {
    @Shadow
    @Final
    protected Fluid content;

    @ModifyExpressionValue(method = "emptyContents", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/material/Fluid;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean createElsewhere$gloamDoesNotEvaporate(boolean evaporates) {
        return evaporates && !GloamFluid.floats(content);
    }
}
