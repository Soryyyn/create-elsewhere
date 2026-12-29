package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.station.GlobalStation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * The trains that are on their way from one Unstable Station to another. A train's schedule asks each tick ({@link #ask}); as soon as it
 * stops asking, because someone took the schedule or drives by hand, a train that has not left yet stays.
 */
public final class Passages {
    /** Ticks between two looks at whether a waiting train may go. */
    private static final int LOOKS = 10;
    private static final Map<UUID, Passage> RUNNING = new HashMap<>();

    /** What a schedule does with the entry it is at. */
    public enum Answer { WAIT, GO_ON, FIND_A_STATION }

    private Passages() {
    }

    public static void register() {
        TeleportInstruction.register();
        PayloadTypeRegistry.clientboundPlay().register(UnstableStationsPayload.TYPE, UnstableStationsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PassagePayload.TYPE, PassagePayload.CODEC);
        UnstableStations.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(RUNNING.values()).forEach(passage -> passage.tick(server)));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            RUNNING.values().forEach(passage -> passage.tell(List.of(handler.player))));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNNING.clear());
    }

    /** A train stands at a station, and its schedule says it teleports. */
    public static Answer ask(MinecraftServer server, Train train, TeleportInstruction to) {
        Passage running = RUNNING.get(train.id);
        if (running != null) {
            running.asked = server.getTickCount();
            return Answer.WAIT;
        }
        GlobalStation here = train.getCurrentStation();
        if (here == null || !UnstableStations.of(server).has(here))
            return Answer.FIND_A_STATION;
        if (to.goesTo(here))
            return Answer.GO_ON;
        if ((server.getTickCount() + train.id.hashCode()) % LOOKS == 0)
            look(server, train, to, here);
        return Answer.WAIT;
    }

    private static void look(MinecraftServer server, Train train, TeleportInstruction to, GlobalStation here) {
        UnstableStationBlockEntity station = at(server, here);
        if (station == null)
            return;
        Way way = way(server, train, to, here, station);
        station.waits(way.lacks, train.carriages.size());
        if (way.crossing == null)
            return;
        Passage passage = new Passage(train, to, here, way.there, server.getTickCount());
        RUNNING.put(train.id, passage);
        passage.tell(server.getPlayerList().getPlayers());
    }

    /** The block of that station, if it is loaded. */
    private static @Nullable UnstableStationBlockEntity at(MinecraftServer server, GlobalStation station) {
        ServerLevel level = server.getLevel(station.getBlockEntityDimension());
        BlockPos pos = station.getBlockEntityPos();
        return level != null && pos != null && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof UnstableStationBlockEntity unstable ? unstable : null;
    }

    private static Way way(MinecraftServer server, Train train, TeleportInstruction to, GlobalStation here, UnstableStationBlockEntity station) {
        List<Way> ways = new ArrayList<>();
        UnstableStations.of(server).each((graph, there) -> {
            if (there != here && to.goesTo(there))
                ways.add(aimedAt(train, there) ? new Way(Wait.ROOM, null, there) : Way.of(Crossing.to(server, train, graph, there), there));
        });
        if (ways.isEmpty())
            return new Way(Wait.NAME, null, null);
        Wait lacks = station.lacks(train.carriages.size());
        if (lacks != Wait.NONE)
            return new Way(lacks, null, null);
        return ways.stream().filter(way -> way.crossing != null).findFirst().orElse(ways.getFirst());
    }

    /** Whether another train is about to come out there. */
    private static boolean aimedAt(Train train, GlobalStation there) {
        return RUNNING.values().stream().anyMatch(passage -> passage.train != train && passage.step == Step.LEAVES && passage.there == there);
    }

    private record Way(Wait lacks, @Nullable Crossing crossing, @Nullable GlobalStation there) {
        static Way of(@Nullable Crossing crossing, GlobalStation there) {
            return new Way(crossing == null ? Wait.ROOM : Wait.NONE, crossing, there);
        }
    }

    private static final class Passage {
        private final Train train;
        private final TeleportInstruction to;
        private final GlobalStation here;
        private GlobalStation there;
        private Step step = Step.LEAVES;
        private int tick;
        private int asked;
        private List<ServerPlayer> riders = List.of();

        Passage(Train train, TeleportInstruction to, GlobalStation here, GlobalStation there, int now) {
            this.train = train;
            this.to = to;
            this.here = here;
            this.there = there;
            asked = now;
        }

        void tick(MinecraftServer server) {
            tick++;
            if (Create.RAILWAYS.trains.get(train.id) != train || step == Step.LEAVES && asked < server.getTickCount() - 1)
                begin(server, Step.OVER);
            else if (step == Step.LEAVES && tick >= step.ticks)
                begin(server, cross(server) ? Step.BETWEEN : Step.OVER);
            else if (step == Step.BETWEEN && (tick >= step.ticks || isThere(server)))
                begin(server, Step.ARRIVES);
            else if (step == Step.ARRIVES && tick >= step.ticks)
                begin(server, Step.OVER);
        }

        private void begin(MinecraftServer server, Step next) {
            step = next;
            tick = 0;
            tell(server.getPlayerList().getPlayers());
            if (next == Step.OVER)
                RUNNING.remove(train.id);
        }

        private boolean cross(MinecraftServer server) {
            UnstableStationBlockEntity station = at(server, here);
            if (station == null || train.getCurrentStation() != here)
                return false;
            Way way = way(server, train, to, here, station);
            station.waits(way.lacks, train.carriages.size());
            if (way.crossing == null)
                return false;
            there = way.there;
            station.pay(train.carriages.size());
            riders = way.crossing.go(server);
            return true;
        }

        /** Whether every wagon that can be seen there has loaded, and everyone who came along sits in it again. */
        private boolean isThere(MinecraftServer server) {
            for (ServerPlayer rider : riders)
                if (!rider.hasDisconnected() && !(rider.getVehicle() instanceof CarriageContraptionEntity))
                    return false;
            ServerLevel level = server.getLevel(there.edgeLocation.getFirst().dimension);
            for (Carriage carriage : train.carriages) {
                Carriage.DimensionalCarriageEntity wagon = carriage.getDimensional(level);
                if (wagon.positionAnchor != null && level.isPositionEntityTicking(BlockPos.containing(wagon.positionAnchor)) && wagon.entity.get() == null)
                    return false;
            }
            return true;
        }

        void tell(List<ServerPlayer> players) {
            PassagePayload payload = new PassagePayload(train.id, step, tick);
            for (ServerPlayer player : players)
                if (ServerPlayNetworking.canSend(player, PassagePayload.TYPE))
                    ServerPlayNetworking.send(player, payload);
        }
    }
}
