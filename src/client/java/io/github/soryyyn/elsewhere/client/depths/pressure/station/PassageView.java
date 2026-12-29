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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The trains on their way from one Unstable Station to another, as this client sees them. The train rocks a little on its rails while specks of
 * Unstable Matter gather round it and slowly sink into it. Once all are in, it is gone from one moment to the next like an enderman, and specks stay
 * behind where it stood. At the other station specks close in on the empty track, and the train is there and rocks until it stands.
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
    /** Ticks an arrived train is still looked after: longer than it shakes, for wagons that this client gets late. */
    private static final int LINGERS = 80;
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
        if (before != null && before.step == Step.LEAVES && payload.step() == Step.BETWEEN && level != null)
            before.blink(level);
        else if (before != null)
            before.stays = before.step == Step.LEAVES;
        if (payload.step() != Step.OVER)
            RUNNING.put(payload.train(), new Passing(payload.step(), payload.tick()));
        else if (before != null && before.step != Step.ARRIVES)
            RUNNING.remove(payload.train());
    }

    /** Whether that is a wagon, or someone in one, that is gone already or not there yet. */
    public static boolean hides(Entity entity) {
        Passing passing = of(entity);
        return passing != null && !passing.isThere();
    }

    /** How far a wagon, or someone in one, is rocked off the place where it stands. */
    public static Vec3 shift(Entity entity, float partialTick) {
        Passing passing = of(entity);
        return passing == null ? Vec3.ZERO : passing.shift(wagon(entity), partialTick);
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

    /** From 0 to 1 between those two ticks, slow at both ends. */
    private static double ease(double tick, double from, double to) {
        double part = Mth.clamp((tick - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    private static final class Passing {
        private static final WagonSwarm.Timing CLOSING_IN = new WagonSwarm.Timing(1, 3, CLOSES_IN - 9, 6);
        private final Step step;
        private int tick;
        /** The wagons as they were last seen, by their place in the train. They still know where they stood once they are gone. */
        private final Map<Integer, CarriageContraptionEntity> seen = new ConcurrentHashMap<>();
        /** The ticks at which a wagon was first seen here, and at which the train went or came: before that, never. */
        private volatile int came = Integer.MAX_VALUE, blinked = Integer.MAX_VALUE;
        /** It doesn't go after all. */
        private volatile boolean stays;

        Passing(Step step, int tick) {
            this.step = step;
            this.tick = tick;
        }

        boolean tick(ClientLevel level, UUID id) {
            // someone who rides along sees it only once their screen has the other dimension
            if (step == Step.ARRIVES && seen.isEmpty() && Minecraft.getInstance().gui.screen() instanceof LevelLoadingScreen)
                return true;
            tick++;
            Train train = Create.RAILWAYS.trains.get(id);
            if (train == null)
                return step == Step.BETWEEN && tick < step.ticks;
            if (step == Step.LEAVES)
                leaves(level, train);
            else if (step == Step.ARRIVES) {
                arrives(level, train);
                return tick < LINGERS;
            }
            return true;
        }

        private void leaves(ClientLevel level, Train train) {
            if (tick >= GOES || tick > COME && seen.values().stream().anyMatch(Entity::isRemoved))
                blink(level);
            if (blinked <= tick)
                return;
            each(level, train, seen::put);
            if (tick <= COME) {
                int left = GOES - tick;
                WagonSwarm.Timing timing = new WagonSwarm.Timing(SINK - tick, 16, left - 14, 14);
                seen.values().forEach(wagon -> WagonSwarm.gather(level, wagon, 1F / COME, 0.4, 2.6, timing, () -> stays));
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

        private void arrives(ClientLevel level, Train train) {
            each(level, train, seen::put);
            if (seen.isEmpty())
                return;
            if (came > tick) {
                came = tick;
                sound(level, ElsewhereSounds.VOIDPORT_PULL, 0.4F, 1.5F);
            }
            if (tick < came + 4)
                seen.values().forEach(wagon -> WagonSwarm.gather(level, wagon, 0.2F, 1.2, 3.2, CLOSING_IN, () -> stays));
            if (tick == came + CLOSES_IN)
                blink(level);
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

        Vec3 shift(CarriageContraptionEntity wagon, float partialTick) {
            double at = tick + partialTick, far;
            if (step == Step.LEAVES)
                far = 0.05 * ease(at, 0, 14) * (1 + ease(at, SINK, GOES));
            else if (step == Step.ARRIVES && isThere()) {
                at -= blinked;
                far = 0.1 * Math.exp(-at / 7);
            } else
                return Vec3.ZERO;
            Vec3 along = wagon.getInitialOrientation().getCounterClockWise().getUnitVec3();
            return wagon.applyRotation(along.scale(far * Math.sin(at * 0.95)), partialTick);
        }
    }
}
