package io.github.soryyyn.elsewhere.gametest.mixin;

import io.github.soryyyn.elsewhere.gametest.HeardSounds;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class HeardSoundsMixin {
    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
        at = @At("HEAD"))
    private void create_elsewhere$hear(@Nullable Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source,
        float volume, float pitch, long seed, CallbackInfo ci) {
        HeardSounds.ALL.add(new HeardSounds.Heard(sound.value(), pitch));
    }
}
