package io.github.soryyyn.elsewhere.gametest.mixin;

import com.mojang.renderpearl.backend.opengl.GlSurface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With {@code -PhiddenTests}, skips the buffer swap of the hidden game window while the client game tests run. On
 * macOS the swap blocks while the screen is locked; screenshots read the offscreen render target, so the tests do not
 * need it. By default the window shows and swaps as usual.
 */
@Mixin(GlSurface.class)
public class NoSwapMixin {
    @Inject(method = "present", at = @At("HEAD"), cancellable = true)
    private void skipSwap(CallbackInfo ci) {
        if (Boolean.getBoolean("create_elsewhere.hiddenTests"))
            ci.cancel();
    }
}
