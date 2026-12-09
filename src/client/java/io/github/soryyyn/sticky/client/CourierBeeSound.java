package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.flight.CourierBee;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * A Mechanical Bee's buzz. Vanilla's bee buzz follows the bee's motion, which a bee on its path never has (it is put
 * where it flies): this one follows how far it moved. Loud in flight, soft when it hovers by a player, still while it
 * seeps through a block.
 */
public class CourierBeeSound extends AbstractTickableSoundInstance {
    /** Volume at full flight speed and hovering. */
    private static final float FLYING = 0.7f, HOVERING = 0.2f;
    /** Blocks a tick it counts as full speed (it flies about 0.28). */
    private static final float FULL_SPEED = 0.28f;
    /** The buzzes of the bees in the world, until the bee is gone. */
    private static final Set<CourierBeeSound> SOUNDS = new HashSet<>();

    private final CourierBee bee;

    private CourierBeeSound(CourierBee bee) {
        super(SoundEvents.BEE_LOOP, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.bee = bee;
        x = bee.getX();
        y = bee.getY();
        z = bee.getZ();
        looping = true;
        delay = 0;
        volume = 0;
    }

    /** Starts the buzz of a bee that came into the client's world. */
    public static void start(CourierBee bee) {
        CourierBeeSound sound = new CourierBeeSound(bee);
        SOUNDS.removeIf(other -> other.isStopped() || other.bee.isRemoved());
        SOUNDS.add(sound);
        Minecraft.getInstance().getSoundManager().queueTickingSound(sound);
    }

    /** The buzzes started and not stopped, for tests. */
    public static Set<CourierBeeSound> sounds() {
        SOUNDS.removeIf(other -> other.isStopped() || other.bee.isRemoved());
        return SOUNDS;
    }

    public CourierBee bee() {
        return bee;
    }

    /** How loud it buzzes now, 0 to 1, before the sound's own volume (for tests). */
    public float loudness() {
        return volume;
    }

    @Override
    public void tick() {
        if (bee.isRemoved()) {
            stop();
            return;
        }
        x = bee.getX();
        y = bee.getY();
        z = bee.getZ();
        float speed = Mth.clamp(bee.flightSpeed() / FULL_SPEED, 0, 1);
        float target = bee.insideBlock() ? 0 : Mth.lerp(speed, HOVERING, FLYING);
        volume += (target - volume) * 0.2f;
        pitch = Mth.lerp(speed, 0.85f, 1.1f);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean canPlaySound() {
        return !bee.isSilent();
    }
}
