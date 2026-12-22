package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.depths.weather.Weathers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Here and not in playStepSound, which many mobs make their own: so every walker's steps ring of ice in a Black Frost. */
@Mixin(Entity.class)
public abstract class EntityStepFrostMixin {
    @Inject(method = "walkingStepSound", at = @At("TAIL"))
    private void create_elsewhere$onIce(BlockPos onPos, BlockState onState, CallbackInfo info) {
        Weathers.stepOnIce((Entity) (Object) this);
    }
}
