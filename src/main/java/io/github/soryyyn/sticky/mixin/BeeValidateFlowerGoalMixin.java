package io.github.soryyyn.sticky.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soryyyn.sticky.bee.BeeFlowers;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Bees keep only a flower their variant pollinates ({@link BeeFlowers}). */
@Mixin(targets = "net.minecraft.world.entity.animal.bee.Bee$ValidateFlowerGoal")
public abstract class BeeValidateFlowerGoalMixin {
    @Shadow
    @Final
    Bee this$0;

    @WrapOperation(method = "isFlower", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/bee/Bee;attractsBees(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean sticky$ownFlowers(BlockState state, Operation<Boolean> original) {
        return BeeFlowers.attracts(this$0, state);
    }
}
