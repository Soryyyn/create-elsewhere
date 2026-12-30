package io.github.soryyyn.elsewhere.gametest.mixin;

import io.github.soryyyn.elsewhere.gametest.HeardSounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.world.phys.Vec3;

/** No sound at all while the client game tests run, whatever the volume settings say. */
@Mixin(SoundEngine.class)
public class SilentSoundMixin {
	@Inject(method = "play", at = @At("HEAD"), cancellable = true)
	private void silent(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		HeardSounds.CLIENT.add(new HeardSounds.Played(sound.getIdentifier(), new Vec3(sound.getX(), sound.getY(), sound.getZ()),
			sound instanceof SoundVolumeAccessor loud ? loud.elsewhere$volume() : 1, sound instanceof SoundVolumeAccessor high ? high.elsewhere$pitch() : 1));
		cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
	}

	@Inject(method = "playDelayed", at = @At("HEAD"), cancellable = true)
	private void silentLater(SoundInstance sound, int delay, CallbackInfo ci) {
		ci.cancel();
	}
}
