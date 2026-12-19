package io.github.soryyyn.elsewhere.gametest.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.soryyyn.elsewhere.gametest.EndBlocksClientGameTest;

/** Lets a test have the singleplayer server kick players who float, as a dedicated one does. */
@Mixin(MinecraftServer.class)
public class StrictFlightMixin {
	@Inject(method = "allowFlight", at = @At("HEAD"), cancellable = true)
	private void asDedicated(CallbackInfoReturnable<Boolean> cir) {
		if (EndBlocksClientGameTest.kicksFloating)
			cir.setReturnValue(false);
	}
}
