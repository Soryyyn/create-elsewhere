package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ElsewhereSounds {
    /** A Sampling Syringe pricking a mob: one sound at one of three pitches. */
    public static final SoundEvent SAMPLING_SYRINGE_SAMPLE = register("item.sampling_syringe.sample");
    /** A full one being emptied into a Cloning Chamber. */
    public static final SoundEvent SAMPLING_SYRINGE_EMPTY = register("item.sampling_syringe.empty");
    /** The Gloam in a Cloning Chamber before its copies come out: as long as it bubbles, 2 seconds. */
    public static final SoundEvent CLONING_CHAMBER_BUBBLE = register("block.cloning_chamber.bubble");
    /** Copies bursting out of a Cloning Chamber. Ringing swells first: the hit comes half a second in. */
    public static final SoundEvent CLONING_CHAMBER_BURST = register("block.cloning_chamber.burst");
    /** A Gloam Gullet opening: one of three at random. */
    public static final SoundEvent GLOAM_GULLET_OPEN = register("block.gloam_gullet.open");
    /** A Gloam Gullet closing: one sound at one of three pitches. */
    public static final SoundEvent GLOAM_GULLET_CLOSE = register("block.gloam_gullet.close");
    /** A package landing in the pool of a Gloam Gullet. */
    public static final SoundEvent GLOAM_GULLET_LAND = register("block.gloam_gullet.land");
    /** A package leaving a Gloam Gullet, and one arriving. */
    public static final SoundEvent GLOAM_GULLET_SEND = register("block.gloam_gullet.send");
    public static final SoundEvent GLOAM_GULLET_RECEIVE = register("block.gloam_gullet.receive");
    /** A Gloam Siphon opening and closing: the Gullet's sounds with subtitles of their own, played higher. */
    public static final SoundEvent GLOAM_SIPHON_OPEN = register("block.gloam_siphon.open");
    public static final SoundEvent GLOAM_SIPHON_CLOSE = register("block.gloam_siphon.close");
    /** The pool of a Gloam Tether opening and closing. */
    public static final SoundEvent TETHER_DELIVERY_OPEN = register("entity.tether_delivery.open");
    public static final SoundEvent TETHER_DELIVERY_CLOSE = register("entity.tether_delivery.close");
    /** A package rising out of it: the Gullet's receiving sound with a subtitle of its own. */
    public static final SoundEvent TETHER_DELIVERY_RECEIVE = register("entity.tether_delivery.receive");
    /** A player taking the package: the closing sound, played higher. */
    public static final SoundEvent TETHER_DELIVERY_TAKE = register("entity.tether_delivery.take");
    /** The pool while a package waits to be taken: a loop of 6 seconds that swells every 3. */
    public static final SoundEvent TETHER_DELIVERY_WAIT = register("entity.tether_delivery.wait");
    /** A Gloam Tether taking over the link of a Gullet: the sound of its pool opening. */
    public static final SoundEvent GLOAM_TETHER_LINK = register("item.gloam_tether.link");

    /** The current on an Upwell: the loop of a Gloam Tether's pool, slower. */
    public static final SoundEvent UPWELL_AMBIENT = register("block.upwell.ambient");

    /** A drop off a Gloamthorn going into a tank: vanilla's of a drop in a cauldron, lower. */
    public static final SoundEvent GLOAMTHORN_DRIP = register("block.gloamthorn.drip");

    /** A Cairn: vanilla's basalt and amethyst, at other pitches. */
    public static final SoundEvent CAIRN_AMBIENT = register("entity.cairn.ambient");
    public static final SoundEvent CAIRN_HURT = register("entity.cairn.hurt");
    public static final SoundEvent CAIRN_DEATH = register("entity.cairn.death");
    /** Its stones landing on each other, and lifting off again. */
    public static final SoundEvent CAIRN_SETTLE = register("entity.cairn.settle");
    public static final SoundEvent CAIRN_RISE = register("entity.cairn.rise");

    /** An item coming apart in an Unmaker: vanilla's vault, at another pitch. */
    public static final SoundEvent UNMAKER_UNMAKE = register("block.unmaker.unmake");

    private ElsewhereSounds() {
    }

    private static SoundEvent register(String path) {
        Identifier id = CreateElsewhere.asResource(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
    }
}
