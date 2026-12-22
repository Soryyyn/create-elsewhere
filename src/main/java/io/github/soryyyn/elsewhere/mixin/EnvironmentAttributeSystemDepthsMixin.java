package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.depths.DepthLight;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** It gets darker on the way down under the End ({@link DepthLight}). */
@Mixin(EnvironmentAttributeSystem.class)
public abstract class EnvironmentAttributeSystemDepthsMixin {
    @Inject(method = "addStaticLayers", at = @At("TAIL"))
    private static void create_elsewhere$darken(EnvironmentAttributeSystem.Builder builder, LevelAccessor level, CallbackInfo ci) {
        if (level instanceof Level loaded && loaded.dimension() == Level.END)
            DepthLight.addTo(builder, loaded);
    }
}
