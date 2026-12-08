package io.github.soryyyn.sticky.mixin;

import io.github.soryyyn.sticky.bee.BeeBiomes;
import io.github.soryyyn.sticky.bee.BeeFlowers;
import java.util.function.Predicate;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Bees look for the flowers their variant pollinates ({@link BeeFlowers}), and take the look of where they gather. */
@Mixin(targets = "net.minecraft.world.entity.animal.bee.Bee$BeePollinateGoal")
public abstract class BeePollinateGoalMixin {
    @Shadow
    @Final
    Bee this$0;

    @ModifyArg(method = "findNearbyFlower", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/blockscan/OrderedBlockMatcher;filterState(Ljava/util/function/Predicate;)Lnet/minecraft/world/level/blockscan/OrderedBlockMatcher;"))
    private Predicate<BlockState> sticky$ownFlowers(Predicate<BlockState> flowers) {
        Bee bee = this$0;
        return state -> BeeFlowers.attracts(bee, state);
    }

    @Inject(method = "stop", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/bee/Bee;setHasNectar(Z)V"))
    private void sticky$acclimatize(CallbackInfo ci) {
        BeeBiomes.pollinated(this$0);
    }
}
