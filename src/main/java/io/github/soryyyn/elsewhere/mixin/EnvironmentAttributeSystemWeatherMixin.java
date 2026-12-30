package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.weather.EndAir;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The End's light and fog go with its weather ({@link EndAir}). */
@Mixin(EnvironmentAttributeSystem.class)
public abstract class EnvironmentAttributeSystemWeatherMixin {
    @Inject(method = "addStaticLayers", at = @At("TAIL"))
    private static void create_elsewhere$weather(EnvironmentAttributeSystem.Builder builder, LevelAccessor level, CallbackInfo ci) {
        if (level instanceof Level loaded && loaded.dimension() == Level.END)
            EndAir.addTo(builder, loaded);
    }
}
