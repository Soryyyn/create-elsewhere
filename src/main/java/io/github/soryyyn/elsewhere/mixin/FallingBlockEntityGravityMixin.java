package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soryyyn.elsewhere.lost.Gravity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A block that falls up lands on the ceiling. */
@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityGravityMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/FallingBlockEntity;onGround()Z"))
    private boolean create_elsewhere$onCeiling(FallingBlockEntity self, Operation<Boolean> original) {
        return original.call(self) || self.verticalCollision && !self.verticalCollisionBelow && Gravity.weight(self) < 0;
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;below()Lnet/minecraft/core/BlockPos;"))
    private BlockPos create_elsewhere$whereItFalls(BlockPos pos, Operation<BlockPos> original) {
        return Gravity.below(((FallingBlockEntity) (Object) this).level(), pos);
    }
}
