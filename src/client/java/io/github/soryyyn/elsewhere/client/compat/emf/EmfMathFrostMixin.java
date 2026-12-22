package io.github.soryyyn.elsewhere.client.compat.emf;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.animation.math.EMFMath;
import traben.entity_model_features.utils.EMFEntity;

/**
 * A mob whose model and animations come from a resource pack (Entity Model Features) stands still in the ice too. EMF adds the
 * part of a tick to the mob's age itself, so it would tremble, and some animations add up the time between two frames. In a
 * mixin config of its own that is not required: if EMF changes, only this is lost.
 */
@Pseudo
@Mixin(EMFMath.class)
public abstract class EmfMathFrostMixin {
    /** What EMF itself takes for no time while the game is paused. */
    @Unique
    private static final float NO_TIME = 1.0E-9f;

    @Shadow
    private static EMFEntity emfEntity() {
        throw new AssertionError();
    }

    @ModifyReturnValue(method = "getTickDelta", at = @At("RETURN"))
    private static float create_elsewhere$holdTick(float partialTicks) {
        return create_elsewhere$drawsFrozen() ? 1 : partialTicks;
    }

    @ModifyReturnValue(method = "getFrameTime", at = @At("RETURN"))
    private static float create_elsewhere$holdFrame(float seconds) {
        return create_elsewhere$drawsFrozen() ? NO_TIME : seconds;
    }

    @Unique
    private static boolean create_elsewhere$drawsFrozen() {
        return emfEntity() instanceof Entity entity && FrozenMobs.isFrozen(entity);
    }
}
