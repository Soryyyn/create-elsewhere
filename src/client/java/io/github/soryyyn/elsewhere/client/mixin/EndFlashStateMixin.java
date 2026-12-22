package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EndFlashState;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The End doesn't flash while it has weather: not in the sky, not on the ground, and without its sound. */
@Mixin(EndFlashState.class)
public abstract class EndFlashStateMixin {
    @ModifyReturnValue(method = "calculateIntensity", at = @At("RETURN"))
    private float create_elsewhere$dim(float intensity) {
        Level level = Minecraft.getInstance().level;
        return level == null ? intensity : intensity * (1 - EndWeather.strength(level, 0));
    }
}
