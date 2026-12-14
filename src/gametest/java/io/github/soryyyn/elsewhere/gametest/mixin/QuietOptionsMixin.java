package io.github.soryyyn.elsewhere.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;

/**
 * Mutes the game and turns vsync off while the client game tests run. Fabric's game test resets the options at the
 * end of their constructor; this runs after it (higher priority). Without vsync the frame swap cannot stall the run
 * while the display sleeps.
 */
@Mixin(value = Options.class, priority = 2000)
public class QuietOptionsMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void quiet(CallbackInfo ci) {
		Options options = (Options) (Object) this;
		options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
		options.enableVsync().set(false);
	}
}
