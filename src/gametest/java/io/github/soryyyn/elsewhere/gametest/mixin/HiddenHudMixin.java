package io.github.soryyyn.elsewhere.gametest.mixin;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.impl.client.gametest.FabricClientGameTestRunner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every test starts without hotbar, hand and chat in its pictures. The game keeps them hidden from one world to the next,
 * so else a picture depends on which test ran before. {@code Hud.shot} takes one with them.
 */
@Mixin(value = FabricClientGameTestRunner.class, remap = false)
public class HiddenHudMixin {
    @Inject(method = "setupInitialGameTestState", at = @At("TAIL"))
    private static void hide(ClientGameTestContext context, CallbackInfo ci) {
        context.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
    }
}
