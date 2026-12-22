package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.elsewhere.client.depths.weather.WeatherView;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The gusts of a Pressure Wind tilt the view of who stands in them, and a comet that comes down shakes it. */
@Mixin(GameRenderer.class)
public abstract class GameRendererGustMixin {
    // the method returns early for who isn't hurt
    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void create_elsewhere$tilt(CameraRenderState camera, PoseStack poses, CallbackInfo ci) {
        WeatherView.tilt(poses);
    }
}
