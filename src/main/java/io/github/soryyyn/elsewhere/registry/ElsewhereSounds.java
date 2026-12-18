package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ElsewhereSounds {
    /** The Gloam in a Cloning Chamber before its copies come out: as long as it bubbles, 2 seconds. */
    public static final SoundEvent CLONING_CHAMBER_BUBBLE = register("block.cloning_chamber.bubble");
    /** Copies bursting out of a Cloning Chamber. Ringing swells first: the hit comes half a second in. */
    public static final SoundEvent CLONING_CHAMBER_BURST = register("block.cloning_chamber.burst");

    private ElsewhereSounds() {
    }

    private static SoundEvent register(String path) {
        Identifier id = CreateElsewhere.asResource(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
    }
}
