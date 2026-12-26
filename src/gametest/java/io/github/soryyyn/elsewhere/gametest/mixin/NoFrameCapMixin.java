package io.github.soryyyn.elsewhere.gametest.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The client game tests go one tick a frame, so the game's limit of 120 frames a second would limit the ticks too.
 * The option can't lift it: the test runner sets all options back to their defaults before every test.
 */
@Mixin(FramerateLimitTracker.class)
public class NoFrameCapMixin {
    @Inject(method = "getFramerateLimit", at = @At("HEAD"), cancellable = true)
    private void unlimited(CallbackInfoReturnable<Integer> cir) {
        if (Integer.getInteger("create_elsewhere.testTicks", 20) > 20)
            cir.setReturnValue(260);
    }
}
