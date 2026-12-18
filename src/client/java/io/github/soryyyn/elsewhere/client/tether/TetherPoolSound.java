package io.github.soryyyn.elsewhere.client.tether;

import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.tether.TetherDelivery;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** The loop of a {@link TetherDelivery pool}: it fades in as a package rises and out once that is taken. */
public class TetherPoolSound extends AbstractTickableSoundInstance {
    private static final float VOLUME = 0.4f;
    private static final int FADE_IN_TICKS = 20, FADE_OUT_TICKS = 8;

    private final TetherDelivery pool;

    private TetherPoolSound(TetherDelivery pool) {
        super(ElsewhereSounds.TETHER_DELIVERY_WAIT, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.pool = pool;
        looping = true;
        volume = 0;
        x = pool.getX();
        y = pool.getY();
        z = pool.getZ();
    }

    public static void register() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof TetherDelivery pool)
                Minecraft.getInstance().getSoundManager().play(new TetherPoolSound(pool));
        });
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        boolean waiting = !pool.isRemoved() && pool.rising(0) >= 0 && pool.taken(1) == 0;
        volume = waiting ? Math.min(VOLUME, volume + VOLUME / FADE_IN_TICKS)
            : Math.max(0, volume - VOLUME / FADE_OUT_TICKS);
        if (pool.isRemoved() && volume == 0)
            stop();
    }
}
