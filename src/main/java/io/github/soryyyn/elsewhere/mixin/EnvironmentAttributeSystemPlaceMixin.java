package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.lost.Place;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In a bubble of another dimension that dimension's rules hold ({@link Place}). */
@Mixin(EnvironmentAttributeSystem.class)
public abstract class EnvironmentAttributeSystemPlaceMixin {
    @Inject(method = "addDynamicLayers", at = @At("TAIL"))
    private static void create_elsewhere$bubbles(EnvironmentAttributeSystem.Builder builder, Level level, CallbackInfo ci) {
        Place.addTo(builder, level);
    }
}
