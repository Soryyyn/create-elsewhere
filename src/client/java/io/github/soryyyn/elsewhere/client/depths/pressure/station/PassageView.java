package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.client.Create;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import io.github.soryyyn.elsewhere.depths.pressure.station.PassagePayload;
import io.github.soryyyn.elsewhere.depths.pressure.station.Step;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.Collections;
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
 * The trains on their way from one Unstable Station to another, as this client sees them. Something grabs the train, thud after thud, ever
 * faster: each slams it into its springs and a wave of specks into it, and lifts chips off the ground. Then all goes still and floats, and
 * within one tick the train is gone. Its outline hangs in the air until a blow scatters it. At the other station the outline comes first,
 * and with the blow the train is there and drops onto its springs.
 */
public final class PassageView {
    /** The ticks at which the train is grabbed. */
    private static final int[] THUDS = {1, 14, 25, 34, 41, 46};
    private static final int STILL = 48;
    /** The blow that scatters the outline, a little before the server takes the train away, and the tick at which the train is gone before that. */
    private static final int BLOWS = Step.LEAVES.ticks - 2, GONE = BLOWS - HungChip.RUSHES;
    /** How fast what floats rises, in blocks a tick, and how far above the rails a train is when it goes and when it comes. */
    static final double FLOATS = 0.045, RISES = 0.7;
    /** Ticks an outline takes until the train is in it, and then until the train is down on its springs. */
    private static final int FORMS = 16, FALLS = 4;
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
            before.goes(level);
        else if (before != null)
            before.air = HungChip.Air.FALLS;
        if (payload.step() != Step.OVER)
            RUNNING.put(payload.train(), new Passing(payload.step(), payload.tick()));
        else if (before != null && before.step != Step.ARRIVES)
            RUNNING.remove(payload.train());
    }

    /** Whether that is a wagon, or someone in one, that is gone already or not there yet. */
    public static boolean hides(Entity entity) {
        Passing passing = of(entity);
        return passing != null && (passing.gone || passing.step == Step.BETWEEN || passing.step == Step.ARRIVES && !passing.isThere(wagon(entity)));
    }

    /** How far a wagon, or someone in one, is shaken off the place where it stands. */
    public static Vec3 shift(Entity entity, float partialTick) {
        Passing passing = of(entity);
        return passing == null ? Vec3.ZERO : passing.shift(wagon(entity), partialTick);
    }

    /** How far the eye of someone in a wagon goes up and down with it: only as the wagon floats and drops, without the shakes. */
    public static double lift(Entity entity, float partialTick) {
        Passing passing = of(entity);
        return passing == null ? 0 : passing.lift(wagon(entity), partialTick);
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
        private final Step step;
        private int tick;
        /** The wagons as they were last seen, by their place in the train. They still know where they stood once they are gone. */
        private final Map<Integer, CarriageContraptionEntity> seen = new ConcurrentHashMap<>();
        private volatile HungChip.Air air = HungChip.Air.SHAKES;
        private volatile boolean gone;
        private boolean blown;
        /** The tick at which each wagon was first seen here. */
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
            if (step == Step.LEAVES)
                leaves(level, train);
            else if (step == Step.ARRIVES) {
                arrives(level, train);
                return tick < LINGERS;
            }
            return true;
        }

        private void leaves(ClientLevel level, Train train) {
            if (tick >= GONE || tick > STILL && seen.values().stream().anyMatch(Entity::isRemoved))
                vanishes(level);
            if (tick >= BLOWS)
                goes(level);
            if (gone)
                return;
            each(level, train, seen::put);
            for (int i = 0; i < THUDS.length; i++) {
                int left = THUDS[i] - tick;
                float hard = (i + 1F) / THUDS.length;
                if (left > 0 && i > 0)
                    seen.values().forEach(wagon -> WagonBurst.rush(level, wagon, left, hard));
                else if (left == 0) {
                    seen.values().forEach(wagon -> WagonBurst.lift(level, wagon, (int) (30 * hard), () -> air));
                    WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_SHUT, 0.4F + 0.6F * hard, 0.45F + 0.35F * hard);
                }
            }
            // the swell of both ends with the sound: at this speed that is when all goes still
            if (tick == 1)
                WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_STRAIN, 0.5F, 0.72F);
            if (tick == 10)
                WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_PULL, 0.9F, 0.92F);
            if (tick == STILL)
                air = HungChip.Air.FLOATS;
        }

        private void vanishes(ClientLevel level) {
            if (gone)
                return;
            seen.values().removeIf(wagon -> wagon.level() != level);
            seen.values().forEach(wagon -> WagonBurst.outline(level, wagon, shift(wagon, 0), false, HungChip.RUSHES));
            WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_SHUT, 0.8F, 1.6F);
            air = HungChip.Air.RUSHES_IN;
            gone = true;
        }

        void goes(ClientLevel level) {
            vanishes(level);
            if (blown)
                return;
            blown = true;
            seen.values().forEach(wagon -> WagonBurst.blow(level, wagon));
            blow(level);
        }

        private void blow(ClientLevel level) {
            WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_THUMP, 2, 0.55F);
            WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_THUMP, 1, 0.85F);
        }

        private void arrives(ClientLevel level, Train train) {
            boolean first = came.isEmpty();
            each(level, train, (index, wagon) -> {
                seen.put(index, wagon);
                if (came.putIfAbsent(index, tick) == null)
                    WagonBurst.outline(level, wagon, shift(wagon, 0), true, FORMS);
                int since = tick - came.get(index) - FORMS;
                if (since == 0)
                    WagonBurst.blow(level, wagon);
                else if (since == FALLS)
                    WagonBurst.kick(level, wagon);
            });
            if (came.isEmpty())
                return;
            int since = tick - Collections.min(came.values()) - FORMS;
            if (first)
                WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_PULL, 0.8F, 2);
            else if (since == 0)
                blow(level);
            else if (since == FALLS)
                WagonBurst.sound(level, seen.values(), ElsewhereSounds.VOIDPORT_SHUT, 1, 0.6F);
        }

        boolean isThere(CarriageContraptionEntity wagon) {
            Integer since = came.get(wagon.carriageIndex);
            return since != null && tick >= since + FORMS;
        }

        private static void each(ClientLevel level, Train train, BiConsumer<Integer, CarriageContraptionEntity> does) {
            for (int i = 0; i < train.carriages.size(); i++) {
                Carriage.DimensionalCarriageEntity there = train.carriages.get(i).getDimensionalIfPresent(level.dimension());
                CarriageContraptionEntity wagon = there == null ? null : there.entity.get();
                if (wagon != null && wagon.isAlive() && wagon.level() == level && wagon.validForRender)
                    does.accept(i, wagon);
            }
        }

        double lift(CarriageContraptionEntity wagon, float partialTick) {
            double at = tick + partialTick;
            return switch (step) {
                case LEAVES -> RISES * floats(wagon, at);
                case BETWEEN -> RISES;
                case ARRIVES -> Math.max(0, drops(sinceBlow(wagon, at)));
                case OVER -> 0;
            };
        }

        /** From 0 to 1 while a wagon that is about to go floats up. */
        private static double floats(CarriageContraptionEntity wagon, double at) {
            return ease(Math.min(at, GONE), STILL + wagon.carriageIndex * 0.8, GONE + 2);
        }

        private double sinceBlow(CarriageContraptionEntity wagon, double at) {
            return at - came.getOrDefault(wagon.carriageIndex, tick) - FORMS;
        }

        /** How far off the rails a wagon is, that long after it came: down into its springs and up again. */
        private static double drops(double since) {
            double falls = Mth.clamp(since / FALLS, 0, 1);
            return RISES - (RISES + 0.27) * falls * falls + 0.35 * ease(since, FALLS, FALLS + 4) - 0.08 * ease(since, FALLS + 4, FALLS + 9);
        }

        Vec3 shift(CarriageContraptionEntity wagon, float partialTick) {
            double at = tick + partialTick, up, shaken;
            if (step == Step.LEAVES) {
                double grabbed = Math.min(at, STILL), last = 0;
                up = -0.1 * ease(grabbed, 0, STILL);
                shaken = 0;
                for (int i = 0; i < THUDS.length && THUDS[i] <= grabbed; i++) {
                    double since = grabbed - THUDS[i], hard = (i + 1.0) / THUDS.length;
                    up -= (0.07 + 0.2 * hard) * (since < 1.5 ? since / 1.5 : Math.exp((1.5 - since) / 3));
                    shaken = Mth.lerp(ease(since, 0, 1), last, hard) * (0.5 + 0.5 * Math.exp(-since / 4));
                    last = shaken;
                }
                up += (RISES - up) * floats(wagon, at);
                shaken *= 1 - ease(at, STILL, STILL + 2);
            } else if (step == Step.ARRIVES) {
                double since = sinceBlow(wagon, at), left = 1 - Mth.clamp((since - FALLS) / 20, 0, 1);
                up = drops(since);
                shaken = since < FALLS ? 0 : left * left * left;
            } else
                return Vec3.ZERO;
            double phase = at * 2.4 + wagon.carriageIndex * 1.3;
            Direction along = wagon.getInitialOrientation().getCounterClockWise();
            return wagon.applyRotation(along.getUnitVec3().scale(0.19 * shaken * Math.sin(phase))
                .add(along.getClockWise().getUnitVec3().scale(0.26 * shaken * Math.sin(phase * 0.8)))
                .add(0, 0.1 * shaken * Math.cos(phase * 1.4) + up, 0), partialTick);
        }
    }
}
