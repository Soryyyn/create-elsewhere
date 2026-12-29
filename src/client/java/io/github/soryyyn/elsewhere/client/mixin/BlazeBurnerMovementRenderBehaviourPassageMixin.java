package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.content.processing.burner.BlazeBurnerMovementRenderBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The burner that drives a train doesn't smoke while the train is not seen ({@link PassageView}). */
@Mixin(BlazeBurnerMovementRenderBehaviour.class)
public abstract class BlazeBurnerMovementRenderBehaviourPassageMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noSmoke(MovementContext context, CallbackInfo ci) {
        if (context.contraption.entity != null && PassageView.hides(context.contraption.entity))
            ci.cancel();
    }
}
