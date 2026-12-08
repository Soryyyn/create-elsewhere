package io.github.soryyyn.sticky.mixin;

import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sculk bees gather nectar sitting on sculk sensors, and like wardens they don't set them off by standing on them (a
 * sensor stepped on goes off whatever the entity, past the vibration dampening that keeps Sculk bees quiet).
 */
@Mixin(SculkSensorBlock.class)
public abstract class SculkSensorStepMixin {
    @Inject(method = "stepOn", at = @At("HEAD"), cancellable = true)
    private void sticky$sculkBeeSteps(Level level, BlockPos pos, BlockState state, Entity entity, CallbackInfo ci) {
        if (entity instanceof Bee bee && Bees.variant(bee) == BeeVariant.SCULK)
            ci.cancel();
    }
}
