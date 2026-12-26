package io.github.soryyyn.elsewhere.gametest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.sounds.SoundEvent;

/** What the server had played at a place, for tests: the game tests themselves are silent. */
public final class HeardSounds {
    public record Heard(SoundEvent sound, float pitch) {
    }

    public static final List<Heard> ALL = new CopyOnWriteArrayList<>();

    private HeardSounds() {
    }
}
