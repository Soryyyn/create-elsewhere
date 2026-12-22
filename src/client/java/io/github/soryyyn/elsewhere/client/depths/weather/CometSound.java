package io.github.soryyyn.elsewhere.client.depths.weather;

import io.github.soryyyn.elsewhere.depths.weather.Comet;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** The whistle of a comet. One that is meant for the player is heard from far up, deeper and louder the closer it is. */
final class CometSound extends AbstractTickableSoundInstance {
    private final Comet comet;

    CometSound(Comet comet) {
        super(ElsewhereSounds.COMET_FALL, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
        this.comet = comet;
        looping = true;
        attenuation = Attenuation.NONE;
        tick();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (comet.isRemoved() || minecraft.player == null) {
            stop();
            return;
        }
        x = comet.getX();
        y = comet.getY();
        z = comet.getZ();
        float far = comet.distanceTo(minecraft.player), reach = comet.isAimed() ? 260 : 80;
        float close = Mth.clamp(1 - far / reach, 0, 1);
        volume = close * close * (comet.isAimed() ? 1 : 0.7f);
        pitch = (0.5f + 1.3f * (1 - close)) * comet.pitch();
    }
}
