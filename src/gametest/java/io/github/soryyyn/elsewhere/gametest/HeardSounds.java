package io.github.soryyyn.elsewhere.gametest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

/** What would have been heard, for tests: the game tests themselves are silent. */
public final class HeardSounds {
    public record Heard(SoundEvent sound, float pitch) {
    }

    public record Played(Identifier sound, Vec3 at, float volume, float pitch) {
    }

    /** What the server had played at a place. */
    public static final List<Heard> ALL = new CopyOnWriteArrayList<>();
    /** What the client was about to play, its own sounds too. */
    public static final List<Played> CLIENT = new CopyOnWriteArrayList<>();

    private HeardSounds() {
    }
}
