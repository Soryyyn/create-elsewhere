package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.client.Create;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import io.github.soryyyn.elsewhere.depths.pressure.station.PassagePayload;
import io.github.soryyyn.elsewhere.depths.pressure.station.Step;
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
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The trains on their way from one Unstable Station to another, as this client sees them. A train sinks into its springs and shakes harder
 * and harder while specks race into it, then every wagon bursts and is gone within one tick; at the other station it bursts out of nothing.
 */
public final class PassageView {
    /** Ticks an arrived train is still looked after: longer than it shakes, for wagons that this client gets late. */
    private static final int LINGERS = 40;
    /**
     * The tick at which a train bursts and is not drawn any more, a little before the server takes it away: that can come between two ticks,
     * and specks only show from the next one.
     */
    private static final int BURSTS = Step.LEAVES.ticks - 2;
    /** The tick at which the shaking stops for a moment, right before that. */
    private static final int STILL = BURSTS - 3;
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
        if (before != null && before.step == Step.LEAVES && payload.step() == Step.BETWEEN && level != null && !before.gone)
            before.burst(level);
        if (payload.step() != Step.OVER)
            RUNNING.put(payload.train(), new Passing(payload.step(), payload.tick()));
        else if (before != null && before.step != Step.ARRIVES)
            RUNNING.remove(payload.train());
    }

    /** Whether that is a wagon, or someone in one, that is gone already or not there yet. */
    public static boolean hides(Entity entity) {
        Passing passing = of(entity);
        return passing != null && (passing.gone || passing.step == Step.BETWEEN || passing.step == Step.ARRIVES && !passing.came.containsKey(wagon(entity).carriageIndex));
    }

    /** How far a wagon, or someone in one, is shaken off the place where it stands. */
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
    private static double ease(double tick, int from, int to) {
        double part = Mth.clamp((tick - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    private static final class Passing {
        private final Step step;
        private int tick;
        /** The wagons as they were last seen, by their place in the train. They still know where they stood once they are gone. */
        private final Map<Integer, CarriageContraptionEntity> seen = new ConcurrentHashMap<>();
        /** Whether it has burst here already. */
        private volatile boolean gone;
        /** The tick at which each wagon burst out of nothing. */
        private final Map<Integer, Integer> came = new ConcurrentHashMap<>();

        Passing(Step step, int tick) {
            this.step = step;
            this.tick = tick;
        }

        boolean tick(ClientLevel level, UUID id) {
            // someone who rides along sees it only once their screen has the other dimension
            if (step == Step.ARRIVES && came.isEmpty() && Minecraft.getInstance().gui.screen() instanceof LevelLoadingScreen)
                return true;
            tick++;
            Train train = Create.RAILWAYS.trains.get(id);
            if (train == null)
                return step == Step.BETWEEN && tick < step.ticks;
            if (step == Step.LEAVES) {
                if (!gone && (tick >= BURSTS || tick >= STILL && seen.values().stream().anyMatch(Entity::isRemoved)))
                    burst(level);
                if (gone)
                    return true;
                each(level, train, seen::put);
                if (tick == 1)
                    WagonBurst.loads(level, seen.values());
                if (tick < STILL)
                    seen.values().forEach(wagon -> WagonBurst.rush(level, wagon, STILL + 1 - tick));
            } else if (step == Step.ARRIVES) {
                boolean first = came.isEmpty();
                each(level, train, (index, wagon) -> {
                    if (came.putIfAbsent(index, tick) == null) {
                        seen.put(index, wagon);
                        WagonBurst.burst(level, wagon);
                    }
                });
                if (first)
                    WagonBurst.thumps(level, seen.values(), 0.7F);
                return tick < LINGERS;
            }
            return true;
        }

        private static void each(ClientLevel level, Train train, BiConsumer<Integer, CarriageContraptionEntity> does) {
            for (int i = 0; i < train.carriages.size(); i++) {
                Carriage.DimensionalCarriageEntity there = train.carriages.get(i).getDimensionalIfPresent(level.dimension());
                CarriageContraptionEntity wagon = there == null ? null : there.entity.get();
                if (wagon != null && wagon.isAlive() && wagon.level() == level && wagon.validForRender)
                    does.accept(i, wagon);
            }
        }

        void burst(ClientLevel level) {
            gone = true;
            seen.values().removeIf(wagon -> wagon.level() != level);
            seen.values().forEach(wagon -> WagonBurst.burst(level, wagon));
            WagonBurst.thumps(level, seen.values(), 0.8F);
        }

        Vec3 shift(CarriageContraptionEntity wagon, float partialTick) {
            double at = tick + partialTick, sunk, shaken;
            if (step == Step.LEAVES) {
                sunk = 0.17 * ease(at, 0, 3) - 0.1 * ease(at, 3, 7) + 0.12 * ease(at, 12, 26);
                shaken = ease(at, 4, 24) * (1 - ease(at, STILL, BURSTS));
            } else if (step == Step.ARRIVES) {
                double since = at - came.getOrDefault(wagon.carriageIndex, tick), left = 1 - Mth.clamp(since / 18, 0, 1);
                sunk = 0.24 * ease(since, 0, 2) - 0.3 * ease(since, 2, 6) + 0.06 * ease(since, 6, 11);
                shaken = left * left * left;
            } else
                return Vec3.ZERO;
            double phase = at * 2.4 + wagon.carriageIndex * 1.3;
            Direction along = wagon.getInitialOrientation().getCounterClockWise();
            return wagon.applyRotation(along.getUnitVec3().scale(0.19 * shaken * Math.sin(phase))
                .add(along.getClockWise().getUnitVec3().scale(0.26 * shaken * Math.sin(phase * 0.8)))
                .add(0, 0.1 * shaken * Math.cos(phase * 1.4) - sunk, 0), partialTick);
        }
    }
}
