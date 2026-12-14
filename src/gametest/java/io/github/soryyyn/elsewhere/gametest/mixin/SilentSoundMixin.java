package io.github.soryyyn.elsewhere.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;

/** No sound at all while the client game tests run, whatever the volume settings say. */
@Mixin(SoundEngine.class)
public class SilentSoundMixin {
	@Inject(method = "play", at = @At("HEAD"), cancellable = true)
	private void silent(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
	}

	@Inject(method = "playDelayed", at = @At("HEAD"), cancellable = true)
	private void silentLater(SoundInstance sound, int delay, CallbackInfo ci) {
		ci.cancel();
	}
}
