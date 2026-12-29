package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.mojang.serialization.Codec;
import com.zurrtum.create.Create;
import com.zurrtum.create.content.trains.graph.EdgePointType;
import com.zurrtum.create.content.trains.graph.TrackGraph;
import com.zurrtum.create.content.trains.station.GlobalStation;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Which of a world's stations are unstable, loaded or not: Create's tracks know only their names. Clients get the list for the schedule's screen. */
public class UnstableStations extends SavedData {
    private static final Codec<UnstableStations> CODEC = GlobalPos.CODEC.listOf().fieldOf("stations").codec().xmap(UnstableStations::new, UnstableStations::list);
    private static final SavedDataType<UnstableStations> TYPE = new SavedDataType<>(CreateElsewhere.asResource("unstable_stations"), UnstableStations::new, CODEC, null);
    private final Set<GlobalPos> places = new HashSet<>();

    private UnstableStations() {
    }

    private UnstableStations(List<GlobalPos> saved) {
        places.addAll(saved);
    }

    private List<GlobalPos> list() {
        return List.copyOf(places);
    }

    public static UnstableStations of(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> of(server).tell(List.of(handler.player)));
    }

    void add(MinecraftServer server, GlobalPos at) {
        if (places.add(at))
            changed(server);
    }

    void forget(MinecraftServer server, GlobalPos at) {
        if (places.remove(at))
            changed(server);
    }

    private void changed(MinecraftServer server) {
        setDirty();
        tell(server.getPlayerList().getPlayers());
    }

    private void tell(List<ServerPlayer> players) {
        UnstableStationsPayload payload = new UnstableStationsPayload(list());
        for (ServerPlayer player : players)
            if (ServerPlayNetworking.canSend(player, UnstableStationsPayload.TYPE))
                ServerPlayNetworking.send(player, payload);
    }

    public boolean has(GlobalStation station) {
        BlockPos at = station.getBlockEntityPos();
        return at != null && station.blockEntityDimension != null && places.contains(GlobalPos.of(station.blockEntityDimension, at));
    }

    /** All that are on those tracks. */
    public List<GlobalStation> on(TrackGraph graph) {
        List<GlobalStation> found = new ArrayList<>();
        for (GlobalStation station : graph.getPoints(EdgePointType.STATION))
            if (has(station))
                found.add(station);
        return found;
    }

    /** All of the world, each with the tracks it is on. */
    public void each(BiConsumer<TrackGraph, GlobalStation> does) {
        for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values())
            on(graph).forEach(station -> does.accept(graph, station));
    }
}
