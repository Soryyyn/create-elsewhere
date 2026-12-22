package io.github.soryyyn.elsewhere.client.depths.weather;

import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** The howl of a Pressure Wind, louder and higher before a gust, and all but gone in the moment before it blows. */
final class WindSound extends AbstractTickableSoundInstance {
    private static WindSound playing;
    /** The calm wind between gusts stays as loud as it howls; above that the howl rises only to this much of its full loudness. */
    private static final float CALM = 0.25f, LOUDEST = 0.75f;

    private WindSound() {
        super(ElsewhereSounds.WEATHER_PRESSURE_WIND, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
        looping = true;
        relative = true;
        attenuation = Attenuation.NONE;
        volume = 0;
    }

    static void blow(Minecraft minecraft) {
        if (playing != null && !playing.isStopped())
            return;
        playing = new WindSound();
        minecraft.getSoundManager().play(playing);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        float howl = minecraft.level == null || minecraft.player == null ? 0 : EndWeather.howl(minecraft.level, minecraft.player.position(), 0);
        boolean still = howl > 0 && EndWeather.isStill(minecraft.level, minecraft.player.position());
        float loud = howl <= CALM ? howl : Mth.clampedMap(howl, CALM, 1, CALM, LOUDEST);
        volume += ((still ? 0.15f * loud : loud) - volume) * (still ? 0.5f : 0.2f);
        pitch += (0.85f + 0.3f * howl - pitch) * 0.2f;
        if (howl == 0)
            stop();
    }
}
