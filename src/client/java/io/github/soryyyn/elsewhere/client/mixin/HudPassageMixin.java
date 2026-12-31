package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.depths.pressure.station.RiderView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link RiderView} lies over the hotbar and all: the loading screen that follows has none either. */
@Mixin(Hud.class)
public abstract class HudPassageMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void create_elsewhere$insideMatter(GuiGraphicsExtractor graphics, DeltaTracker time, CallbackInfo ci) {
        RiderView.drawCover(graphics, time.getGameTimeDeltaPartialTick(false));
    }
}
