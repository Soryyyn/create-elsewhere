package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.AllTransfer;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import io.github.soryyyn.sticky.belt.StickyBelt;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Funnels, hoppers and arms see a vertical Sticky Belt's items, as they do a flat belt's. */
@Mixin(AllTransfer.class)
public abstract class AllTransferStickyMixin {
    @WrapOperation(method = "lambda$register$2", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean create_sticky$verticalItems(BlockState state, Operation<Boolean> original,
                                                       @Local(argsOnly = true) BeltBlockEntity belt) {
        return original.call(state) || StickyBelt.isStickyVertical(belt);
    }
}
