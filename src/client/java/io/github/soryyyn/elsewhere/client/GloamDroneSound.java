package io.github.soryyyn.elsewhere.client;

import io.github.soryyyn.elsewhere.flight.GloamDrone;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * A Gloam Drone's buzz. Vanilla's bee buzz follows the drone's motion, which a drone on its path never has (it is put
 * where it flies): this one follows how far it moved. Loud in flight, soft when it hovers by a player, still while it
 * seeps through a block.
 */
public class GloamDroneSound extends AbstractTickableSoundInstance {
    /** Volume at full flight speed and hovering. */
    private static final float FLYING = 0.7f, HOVERING = 0.2f;
    /** Blocks a tick it counts as full speed (it flies about 0.28). */
    private static final float FULL_SPEED = 0.28f;
    /** The buzzes of the drones in the world, until the drone is gone. */
    private static final Set<GloamDroneSound> SOUNDS = new HashSet<>();

    private final GloamDrone drone;

    private GloamDroneSound(GloamDrone drone) {
        super(SoundEvents.BEE_LOOP, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.drone = drone;
        x = drone.getX();
        y = drone.getY();
        z = drone.getZ();
        looping = true;
        delay = 0;
        volume = 0;
    }

    /** Starts the buzz of a drone that came into the client's world. */
    public static void start(GloamDrone drone) {
        GloamDroneSound sound = new GloamDroneSound(drone);
        SOUNDS.removeIf(other -> other.isStopped() || other.drone.isRemoved());
        SOUNDS.add(sound);
        Minecraft.getInstance().getSoundManager().queueTickingSound(sound);
    }

    /** The buzzes started and not stopped, for tests. */
    public static Set<GloamDroneSound> sounds() {
        SOUNDS.removeIf(other -> other.isStopped() || other.drone.isRemoved());
        return SOUNDS;
    }

    public GloamDrone drone() {
        return drone;
    }

    /** How loud it buzzes now, 0 to 1, before the sound's own volume (for tests). */
    public float loudness() {
        return volume;
    }

    @Override
    public void tick() {
        if (drone.isRemoved()) {
            stop();
            return;
        }
        x = drone.getX();
        y = drone.getY();
        z = drone.getZ();
        float speed = Mth.clamp(drone.flightSpeed() / FULL_SPEED, 0, 1);
        float target = drone.insideBlock() ? 0 : Mth.lerp(speed, HOVERING, FLYING);
        volume += (target - volume) * 0.2f;
        pitch = Mth.lerp(speed, 0.85f, 1.1f);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean canPlaySound() {
        return !drone.isSilent();
    }
}
