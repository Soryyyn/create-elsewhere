package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.depths.pressure.station.RiderView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Who rides a train to another world sees {@link RiderView} in place of the game's own loading screen, but only as long as that may take. */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenPassageMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$insideMatter(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks, CallbackInfo ci) {
        if (!RiderView.holdsAll())
            return;
        RiderView.drawCover(graphics, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        ci.cancel();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noProgress(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks, CallbackInfo ci) {
        if (RiderView.holdsAll())
            ci.cancel();
    }
}
