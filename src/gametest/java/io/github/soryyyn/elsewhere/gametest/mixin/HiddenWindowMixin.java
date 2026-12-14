package io.github.soryyyn.elsewhere.gametest.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * With {@code -PhiddenTests} ({@code create_elsewhere.hiddenTests}), creates the game window hidden while the client
 * game tests run. Rendering goes to an offscreen target, so screenshots still work. By default the window shows.
 */
@Mixin(Window.class)
public class HiddenWindowMixin {
    private static final long SDL_WINDOW_HIDDEN = 0x8L;

    @ModifyArg(method = "createWindow", at = @At(value = "INVOKE",
            target = "Lcom/mojang/renderpearl/api/device/GpuBackend;createWindow(Ljava/lang/String;IIJ)J"), index = 3)
    private long createHidden(long flags) {
        return Boolean.getBoolean("create_elsewhere.hiddenTests") ? flags | SDL_WINDOW_HIDDEN : flags;
    }
}
