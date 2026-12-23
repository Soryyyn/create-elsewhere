package io.github.soryyyn.elsewhere.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;

/**
 * With {@code -PtestTicks=<n>} ({@code create_elsewhere.testTicks}), the client ticks up to n times a second in the client
 * game tests; {@code /tick rate} can only slow it down. {@link FastServerTicksMixin} does the same for the server, which
 * the tests keep in step with the client.
 */
@Mixin(Minecraft.class)
public class FastClientTicksMixin {
    @Inject(method = "getTickTargetMillis", at = @At("HEAD"), cancellable = true)
    private void fast(float defaultTickTargetMillis, CallbackInfoReturnable<Float> cir) {
        int ticks = Integer.getInteger("create_elsewhere.testTicks", 20);
        if (ticks > 20)
            cir.setReturnValue(1000F / ticks);
    }
}
