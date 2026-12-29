package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.client.Create;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import io.github.soryyyn.elsewhere.depths.pressure.station.PassagePayload;
import io.github.soryyyn.elsewhere.depths.pressure.station.Step;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The trains on their way from one Unstable Station to another, as this client sees them. Specks of Unstable Matter gather round the train and slowly
 * sink into it. Once all are in, it is gone from one moment to the next like an enderman, and specks stay behind where it stood. At the other station
 * specks close in on the empty track, and the train is there. Only those see it come who ride in it or are there already: for anyone who gets there
 * later it just stands there, or drives on.
 */
public final class PassageView {
    /** The ticks in which the specks come, and from which on they sink in. */
    private static final int COME = 34, SINK = 30;
    /** The tick at which the train goes, a little before the server takes it away: its sound and its specks come right then on every client. */
    private static final int GOES = Step.LEAVES.ticks - 2;
    /** The ticks the swelling sound takes at its pitch: it ends as the train goes. */
    private static final int SWELL = 40;
    /** Ticks from the first sight of the empty track until the train comes. */
    private static final int CLOSES_IN = 24;
    /** Ticks after its arrival began from which on the train is simply there for whoever sees it first then. */
    private static final int LATE = 20;
    /** By train. Flywheel asks from threads of its own. */
    private static final Map<UUID, Passing> RUNNING = new ConcurrentHashMap<>();

    private PassageView() {
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(PassagePayload.TYPE, (payload, context) -> begin(context.client().level, payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RUNNING.clear());
        ClientTickEvents.END_LEVEL_TICK.register(level -> RUNNING.forEach((train, passing) -> {
            if (!passing.tick(level, train))
                RUNNING.remove(train);
        }));
    }

    private static void begin(@Nullable ClientLevel level, PassagePayload payload) {
        Passing before = RUNNING.get(payload.train());
        if (before != null && level != null)
            before.end(level, payload.step());
        if (payload.step() == Step.OVER)
            RUNNING.remove(payload.train());
        else
            RUNNING.put(payload.train(), new Passing(payload.step(), payload.tick(), before != null && before.rides));
    }

    /** Whether that is a wagon, or someone in one, that is gone already or not there yet. */
    public static boolean hides(Entity entity) {
        Passing passing = of(entity);
        return passing != null && !passing.isThere();
    }

    private static @Nullable Passing of(Entity entity) {
        if (RUNNING.isEmpty())
            return null;
        CarriageContraptionEntity wagon = wagon(entity);
        return wagon == null || wagon.trainId == null ? null : RUNNING.get(wagon.trainId);
    }

    private static @Nullable CarriageContraptionEntity wagon(Entity entity) {
        return entity.getRootVehicle() instanceof CarriageContraptionEntity wagon ? wagon : null;
    }

    private static final class Passing {
        private static final WagonSwarm.Timing CLOSING_IN = new WagonSwarm.Timing(1, 3, CLOSES_IN - 9, 6);
        private final Step step;
        private int tick;
        /** The wagons as they were last seen, by their place in the train. They still know where they stood once they are gone. */
        private final Map<Integer, CarriageContraptionEntity> seen = new ConcurrentHashMap<>();
        /** The ticks at which a wagon was first seen here, and at which the train went or came: before that, never. */
        private volatile int came = Integer.MAX_VALUE, blinked = Integer.MAX_VALUE;
        /** Whether this client's player sits in it, or did as it went. */
        private boolean rides;
        /** The specks around it go out: it doesn't go after all, or it is there already. */
        private volatile boolean over;

        Passing(Step step, int tick, boolean rides) {
            this.step = step;
            this.tick = tick;
            this.rides = rides;
        }

        boolean tick(ClientLevel level, UUID id) {
            tick++;
            Train train = Create.RAILWAYS.trains.get(id);
            if (train == null)
                return step == Step.BETWEEN && tick < step.ticks;
            if (step == Step.LEAVES)
                leaves(level, train);
            return step != Step.ARRIVES || arrives(level, train);
        }

        /** The server is a step further. */
        void end(ClientLevel level, Step next) {
            boolean goes = step == Step.LEAVES && next == Step.BETWEEN, comes = step == Step.ARRIVES && came <= tick;
            over = !goes;
            if (goes || comes)
                blink(level);
        }

        private void leaves(ClientLevel level, Train train) {
            if (tick >= GOES || tick > COME && seen.values().stream().anyMatch(Entity::isRemoved))
                blink(level);
            if (blinked <= tick)
                return;
            each(level, train, seen::put);
            CarriageContraptionEntity seat = wagon(Minecraft.getInstance().player);
            rides = seat != null && train.id.equals(seat.trainId);
            if (tick <= COME) {
                int left = GOES - tick;
                WagonSwarm.Timing timing = new WagonSwarm.Timing(SINK - tick, 16, left - 14, 14);
                seen.values().forEach(wagon -> WagonSwarm.gather(level, wagon, 1F / COME, 0.4, 2.6, timing, () -> over));
            }
            if (tick == 6)
                sound(level, ElsewhereSounds.VOIDPORT_STRAIN, 0.3F, 0.7F);
            if (tick == GOES - SWELL)
                sound(level, ElsewhereSounds.VOIDPORT_PULL, 0.5F, 0.9F);
        }

        /** The train goes, or it comes. */
        void blink(ClientLevel level) {
            if (blinked <= tick)
                return;
            blinked = tick;
            seen.values().removeIf(wagon -> wagon.level() != level);
            seen.values().forEach(wagon -> WagonSwarm.leave(level, wagon));
            sound(level, SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.6F);
        }

        /** Says whether it is still on its way for this client. */
        private boolean arrives(ClientLevel level, Train train) {
            each(level, train, seen::put);
            if (came > tick) {
                if (!rides && tick >= LATE)
                    return false;
                if (seen.isEmpty() || Minecraft.getInstance().gui.screen() instanceof LevelLoadingScreen)
                    return true;
                came = tick;
                sound(level, ElsewhereSounds.VOIDPORT_PULL, 0.4F, 1.5F);
            }
            if (tick < came + 4)
                seen.values().forEach(wagon -> WagonSwarm.gather(level, wagon, 0.2F, 1.2, 3.2, CLOSING_IN, () -> over));
            if (tick < came + CLOSES_IN)
                return true;
            blink(level);
            return false;
        }

        /** Whether the train is seen: until it goes, or from when it came on. */
        boolean isThere() {
            return switch (step) {
                case LEAVES -> tick < blinked;
                case BETWEEN -> false;
                case ARRIVES -> tick >= blinked;
                case OVER -> true;
            };
        }

        private static void each(ClientLevel level, Train train, BiConsumer<Integer, CarriageContraptionEntity> does) {
            for (int i = 0; i < train.carriages.size(); i++) {
                Carriage.DimensionalCarriageEntity there = train.carriages.get(i).getDimensionalIfPresent(level.dimension());
                CarriageContraptionEntity wagon = there == null ? null : there.entity.get();
                if (wagon != null && wagon.isAlive() && wagon.level() == level && wagon.validForRender)
                    does.accept(i, wagon);
            }
        }

        /** From the wagon closest to the listener: one for each would add up. */
        private void sound(ClientLevel level, SoundEvent sound, float volume, float pitch) {
            Vec3 ear = Minecraft.getInstance().gameRenderer.mainCamera().position();
            seen.values().stream().map(wagon -> wagon.getBoundingBox().getCenter()).min(Comparator.comparingDouble(ear::distanceToSqr)).ifPresent(at ->
                level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch, false));
        }
    }
}
