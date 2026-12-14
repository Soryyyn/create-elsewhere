package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.CreativeBanner;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the banner over the first row of the mod's creative tab ({@link CreativeBanner}). */
@Mixin(CreativeModeInventoryScreen.class)
public class CreativeBannerScreenMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void createElsewhere$banner(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (CreativeBanner.isOurTab(CreativeModeInventoryScreenAccessor.createElsewhere$selectedTab())) {
            AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) this;
            CreativeBanner.draw(graphics, screen.createElsewhere$leftPos(), screen.createElsewhere$topPos());
        }
    }
}
