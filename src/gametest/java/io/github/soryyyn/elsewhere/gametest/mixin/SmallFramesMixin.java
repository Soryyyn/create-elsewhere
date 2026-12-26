package io.github.soryyyn.elsewhere.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * With {@code -PhiddenTests} nobody sees the frames between two screenshots, so they are drawn at a tenth of their
 * size: GitHub's machines have no graphics card and spend most of a test on them. They can't be left out, since drawing
 * a frame also builds the chunks. A screenshot draws its own frame at its full size. An open screen stays whole, since
 * it cuts out parts by pixels a small frame doesn't have, and so do the frames
 * {@link io.github.soryyyn.elsewhere.gametest.LoadClientGameTest} measures.
 */
@Mixin(Minecraft.class)
public abstract class SmallFramesMixin {
    @Shadow
    @Final
    public Gui gui;

    @Shadow
    public abstract Window getWindow();

    @WrapMethod(method = "renderFrame")
    private void small(boolean advanceGameTime, Operation<Void> original) {
        if (!Boolean.getBoolean("create_elsewhere.hiddenTests") || System.getProperty("create_elsewhere.load") != null
                || this.gui.screen() != null || this.gui.overlay() != null) {
            original.call(advanceGameTime);
            return;
        }
        Window window = this.getWindow();
        int width = window.getWidth(), height = window.getHeight();
        window.setWidth(Math.max(1, width / 10));
        window.setHeight(Math.max(1, height / 10));
        try {
            original.call(advanceGameTime);
        } finally {
            window.setWidth(width);
            window.setHeight(height);
        }
    }
}
