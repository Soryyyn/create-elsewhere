package io.github.soryyyn.elsewhere.gametest.mixin;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Its own getter needs a sound file, which only one that plays has. */
@Mixin(AbstractSoundInstance.class)
public interface SoundVolumeAccessor {
    @Accessor("volume")
    float elsewhere$volume();

    @Accessor("pitch")
    float elsewhere$pitch();
}
