package io.github.soryyyn.elsewhere.client.pressure.station;

import com.zurrtum.create.client.Create;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import io.github.soryyyn.elsewhere.pressure.station.PassagePayload;
import io.github.soryyyn.elsewhere.pressure.station.Step;
import io.github.soryyyn.elsewhere.pressure.station.WagonPlace;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.GlobalPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The trains on their way from one Unstable Station to another, as this client sees them. The station's windows light up, specks of Unstable Matter gather
 * round the train and stick to it one by one. Once it is full of them, it is gone from one moment to the next like an enderman, and the specks are left
 * hanging where it stood. At the other station specks float up off the track meanwhile, then they fly together to where the train will be, and it is
 * there. Only those see it come who are there already: for anyone who gets there later it just stands there, or drives on. {@link RiderView} is for
 * those who ride in it.
 */
public final class PassageView {
    /** The ticks in which matter comes off the station's lid. */
    static final int LIFTS_FROM = 6, LIFTS_TO = 18;
    /** The ticks in which the specks come, and how much later they do for each wagon further from the station. */
    private static final int COME_FROM = 10, COME_TO = 44, LATER = 4, LATEST = 10;
    /** The ticks in which they land on the train. */
    private static final int LAND_FROM = 46, LAND_TO = 85;
    /** The tick at which the train goes, a little before the server takes it away: its sound and its specks come right then on every client. */
    static final int GOES = Step.LEAVES.ticks - 2;
    /** The ticks the swelling sound takes at its pitch: it ends as the train goes. */
    private static final int SWELL = 40;
    /** The ticks between two specks that are heard as they land. */
    private static final int PATTERS = 3;
    /** The tick from which on specks come off the track at the other station. */
    private static final int STIRS = 12;
    /** Ticks from the first sight of the empty track until the train comes. */
    static final int CLOSES_IN = 24;
    /** Ticks after its arrival began from which on the train is simply there for whoever sees it first then. */
    private static final int LATE = 20;
    /** By train. Flywheel asks from threads of its own. */
    private static final Map<UUID, Passing> RUNNING = new ConcurrentHashMap<>();

    private PassageView() {
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(PassagePayload.TYPE, (payload, context) -> begin(context.client().level, payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            RUNNING.clear();
            StationGlow.clear();
            RiderView.clear();
        }));
        ClientTickEvents.END_LEVEL_TICK.register(level -> {
            RUNNING.values().removeIf(passing -> !passing.tick(level));
            StationGlow.tick(RUNNING.values().stream().flatMap(Passing::busy).collect(Collectors.toSet()));
        });
        ClientTickEvents.END_CLIENT_TICK.register(RiderView::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(RiderView::drawShell);
    }

    private static void begin(@Nullable ClientLevel level, PassagePayload payload) {
        Passing before = RUNNING.get(payload.train());
        if (before != null && level != null)
            before.end(level, payload);
        if (payload.step() == Step.OVER)
            RUNNING.remove(payload.train());
        else
            RUNNING.put(payload.train(), new Passing(payload, before));
    }

    /** Whether that is a wagon, or someone in one, that is gone already or not there yet. */
    public static boolean hides(Entity entity) {
        Passing passing = of(entity);
        return passing != null && !passing.isThere();
    }

    /** Whether nothing comes out of that wagon now: it is about to go, or it is not seen. */
    public static boolean quiets(Entity entity) {
        Passing passing = of(entity);
        return passing != null && (passing.step == Step.LEAVES || !passing.isThere());
    }

    /** Whether that train is on its way, and not seen at the other station yet. */
    static boolean isUnderway(UUID train) {
        Passing passing = RUNNING.get(train);
        return passing != null && (passing.step == Step.LEAVES || passing.step == Step.BETWEEN);
    }

    /** The tick from which on specks come to that wagon, counted from the station. */
    private static int comeFrom(int place) {
        return COME_FROM + Math.min(LATEST, LATER * place);
    }

    /** What that tick before a train goes adds to the specks round one of its wagons. */
    static void gather(Swarm swarm, ClientLevel level, int tick, int place, int wagons) {
        int from = comeFrom(place);
        if (tick >= from)
            swarm.gather(level, Mth.clamp((float) (tick - from) / (COME_TO - from), 0, 1), wagons, LAND_FROM - tick, LAND_TO - tick);
    }

    /** The part of the specks that are up at the other station at that tick before a train goes. */
    static float waiting(int tick) {
        float part = Math.max(0, (float) (tick - STIRS) / (Step.LEAVES.ticks - STIRS));
        return part * part;
    }

    private static @Nullable Passing of(Entity entity) {
        if (RUNNING.isEmpty())
            return null;
        CarriageContraptionEntity wagon = wagon(entity);
        return wagon == null || wagon.trainId == null ? null : RUNNING.get(wagon.trainId);
    }

    static @Nullable CarriageContraptionEntity wagon(Entity entity) {
        return entity.getRootVehicle() instanceof CarriageContraptionEntity wagon ? wagon : null;
    }

    private static final class Passing {
        private final UUID id;
        private final Step step;
        private final PassagePayload.Ends ends;
        private int tick, patters;
        /** The wagons as they were last seen, by their place in the train. They still know where they stood once they are gone. */
        private final Map<Integer, CarriageContraptionEntity> seen = new ConcurrentHashMap<>();
        /** The specks of each wagon, where it leaves and where it will be. */
        private final Map<Integer, Swarm> around = new HashMap<>(), ahead;
        /** The ticks at which a wagon was first seen here, and at which the train went or came: before that, never. */
        private volatile int came = Integer.MAX_VALUE, blinked = Integer.MAX_VALUE;
        /** Whether this client's player sits in it, or did as it went. */
        private boolean rides;

        Passing(PassagePayload payload, @Nullable Passing before) {
            id = payload.train();
            step = payload.step();
            tick = payload.tick();
            ends = payload.ends();
            rides = before != null && before.rides;
            ahead = before != null && before.ends.to().equals(ends.to()) ? before.ahead : new HashMap<>();
        }

        boolean tick(ClientLevel level) {
            tick++;
            Train train = Create.RAILWAYS.trains.get(id);
            if (step == Step.LEAVES || step == Step.BETWEEN)
                stir(level);
            if (train == null) {
                if (step == Step.BETWEEN && tick < step.ticks)
                    return true;
                drops();
                return false;
            }
            if (step == Step.LEAVES)
                leaves(level, train);
            return step != Step.ARRIVES || arrives(level, train);
        }

        /** The stations that have to do with it now. */
        Stream<GlobalPos> busy() {
            return switch (step) {
                case LEAVES -> tick < blinked ? Stream.of(ends.from(), ends.to()) : Stream.of(ends.to());
                case BETWEEN -> Stream.of(ends.to());
                case ARRIVES -> tick < Math.min(blinked, CLOSES_IN) ? Stream.of(ends.to()) : Stream.of();
                case OVER -> Stream.of();
            };
        }

        /** The server is a step further. */
        void end(ClientLevel level, PassagePayload next) {
            boolean goes = step == Step.LEAVES && next.step() == Step.BETWEEN, comes = step == Step.ARRIVES && came <= tick;
            if (goes || comes)
                blink(level);
            else if (step == Step.LEAVES)
                RiderView.fades(id);
            Stream.concat(goes ? Stream.of() : around.values().stream(), next.step() == Step.OVER || !next.ends().to().equals(ends.to()) ? ahead.values().stream() : Stream.of())
                .forEach(swarm -> swarm.off = true);
        }

        /** Nothing comes of it, or it is not seen here. */
        private void drops() {
            RiderView.fades(id);
            Stream.concat(around.values().stream(), ahead.values().stream()).forEach(swarm -> swarm.off = true);
        }

        /** Matter comes off the stations at both ends, and off the track where the train will be. */
        private void stir(ClientLevel level) {
            boolean here = level.dimension() == ends.from().dimension(), there = level.dimension() == ends.to().dimension();
            if (step == Step.LEAVES && tick >= LIFTS_FROM && tick <= LIFTS_TO) {
                if (here)
                    Swarm.lift(level, Swarm.Air.WORLD, ends.from().pos(), 1.5);
                if (there)
                    Swarm.lift(level, Swarm.Air.WORLD, ends.to().pos(), 1);
            }
            if (!there || rides)
                return;
            if (step == Step.LEAVES && tick == LIFTS_FROM)
                sound(level, Vec3.atCenterOf(ends.to().pos()), ElsewhereSounds.UNSTABLE_STATION_WAKE, 0.3F, 0.8F);
            if (step == Step.BETWEEN || tick >= STIRS) {
                float part = step == Step.BETWEEN ? 1 : waiting(tick);
                for (int i = 0; i < ends.stands().size(); i++) {
                    WagonPlace stands = ends.stands().get(i);
                    ahead.computeIfAbsent(i, wagon -> new Swarm(stands)).await(level, part, ends.stands().size());
                }
            }
        }

        private void leaves(ClientLevel level, Train train) {
            if (blinked <= tick)
                return;
            CarriageContraptionEntity seat = Minecraft.getInstance().player == null ? null : wagon(Minecraft.getInstance().player);
            boolean rode = rides;
            rides = seat != null && train.id.equals(seat.trainId);
            if (rode && !rides)
                RiderView.fades(id);
            if (tick >= GOES || tick > COME_TO && seen.values().stream().anyMatch(Entity::isRemoved)) {
                blink(level);
                return;
            }
            each(level, train, seen::put);
            if (rides)
                RiderView.closes(id, tick);
            seen.forEach((place, wagon) -> {
                if (tick >= comeFrom(place))
                    gather(around.computeIfAbsent(place, any -> swarm(wagon)), level, tick, place, train.carriages.size());
            });
            if (tick == LIFTS_FROM)
                sound(level, ElsewhereSounds.UNSTABLE_STATION_WAKE, rides ? 0.2F : 0.5F, 0.7F);
            if (tick == GOES - SWELL)
                sound(level, ElsewhereSounds.UNSTABLE_STATION_GATHER, rides ? 0.3F : 0.7F, 0.9F);
            float loud = rides ? 0.25F * Mth.clampedMap(tick, RiderView.GROWS_AT + RiderView.GROWS - 5, RiderView.SHUTS_AT, 1, 0) : 0.3F;
            if (tick > LAND_FROM && tick >= patters && loud > 0 && level.getRandom().nextFloat() < (float) (tick - LAND_FROM) / (LAND_TO - LAND_FROM)) {
                sound(level, ElsewhereSounds.UNSTABLE_STATION_PATTER, loud, 0.8F + level.getRandom().nextFloat() * 0.4F);
                patters = tick + PATTERS;
            }
            if (rides && tick == RiderView.SHUTS_AT)
                sound(level, ElsewhereSounds.UNSTABLE_STATION_CLOSE, 0.6F, 1);
        }

        private static Swarm swarm(CarriageContraptionEntity wagon) {
            Swarm swarm = new Swarm(WagonPlace.of(wagon, 1));
            swarm.skin = Skin.of(wagon.getContraption());
            return swarm;
        }

        /** The train goes, or it comes. */
        void blink(ClientLevel level) {
            if (blinked <= tick)
                return;
            blinked = tick;
            seen.values().removeIf(wagon -> wagon.level() != level);
            if (step == Step.LEAVES && rides)
                RiderView.holds();
            (step == Step.LEAVES ? around : ahead).values().forEach(swarm -> {
                swarm.comes = step == Step.ARRIVES;
                swarm.over = true;
            });
            sound(level, step == Step.LEAVES ? ElsewhereSounds.UNSTABLE_STATION_GO : ElsewhereSounds.UNSTABLE_STATION_COME, rides ? 0.4F : 0.8F, 1);
        }

        /** Says whether it is still on its way for this client. */
        private boolean arrives(ClientLevel level, Train train) {
            each(level, train, seen::put);
            if (rides && !seen.isEmpty() && !(Minecraft.getInstance().gui.screen() instanceof LevelLoadingScreen) || !rides && came > tick && tick >= LATE) {
                drops();
                return false;
            }
            if (rides)
                return true;
            if (came > tick) {
                if (seen.isEmpty() || Minecraft.getInstance().gui.screen() instanceof LevelLoadingScreen)
                    return true;
                came = tick;
                sound(level, ElsewhereSounds.UNSTABLE_STATION_GATHER, 0.6F, 1.5F);
            }
            if (tick < came + 6)
                seen.forEach((place, wagon) -> {
                    Swarm swarm = ahead.computeIfAbsent(place, any -> swarm(wagon));
                    if (swarm.pulls)
                        return;
                    swarm.place = WagonPlace.of(wagon, 1);
                    swarm.skin = Skin.of(wagon.getContraption());
                    swarm.await(level, 1, train.carriages.size());
                    swarm.pulls = true;
                });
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
                if (wagon != null && wagon.isAlive() && wagon.level() == level && wagon.validForRender && wagon.getContraption() != null)
                    does.accept(i, wagon);
            }
        }

        /** From the wagon closest to the listener: one for each would add up. */
        private void sound(ClientLevel level, SoundEvent sound, float volume, float pitch) {
            Vec3 ear = Minecraft.getInstance().gameRenderer.mainCamera().position();
            seen.values().stream().map(wagon -> wagon.getBoundingBox().getCenter()).min(Comparator.comparingDouble(ear::distanceToSqr)).ifPresent(at ->
                sound(level, at, sound, volume, pitch));
        }

        private static void sound(ClientLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
            level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch, false);
        }
    }
}
