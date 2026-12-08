package io.github.soryyyn.sticky.mixin.belt;

import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import io.github.soryyyn.sticky.belt.StickyBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Where an item is on a vertical Sticky Belt: Create puts every spot of a vertical belt in its first block. */
@Mixin(BeltHelper.class)
public abstract class BeltHelperStickyMixin {
    @Inject(method = "getPositionForOffset", at = @At("HEAD"), cancellable = true)
    private static void create_sticky$verticalPosition(BeltBlockEntity controller, int offset, CallbackInfoReturnable<BlockPos> cir) {
        if (StickyBelt.isStickyVertical(controller))
            cir.setReturnValue(controller.getBlockPos().relative(StickyBelt.forward(controller.getBlockState()), offset));
    }

    @Inject(method = "getVectorForOffset(Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;F)Lnet/minecraft/world/phys/Vec3;",
        at = @At("HEAD"), cancellable = true)
    private static void create_sticky$verticalVector(BeltBlockEntity controller, float offset, CallbackInfoReturnable<Vec3> cir) {
        if (!StickyBelt.isStickyVertical(controller))
            return;
        Direction forward = StickyBelt.forward(controller.getBlockState());
        cir.setReturnValue(Vec3.atCenterOf(controller.getBlockPos()).add(0, forward.getStepY() * (offset - 0.5), 0));
    }
}
