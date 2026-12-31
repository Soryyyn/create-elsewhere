package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.entity.TravellingPoint;
import com.zurrtum.create.content.trains.graph.TrackEdge;
import com.zurrtum.create.content.trains.graph.TrackGraph;
import com.zurrtum.create.content.trains.graph.TrackNode;
import com.zurrtum.create.content.trains.station.GlobalStation;
import io.github.soryyyn.elsewhere.mixin.DimensionalCarriageEntityInvoker;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Takes a whole train off its track and sets it down at a station, in any dimension, with everyone and everything in it. It goes by the
 * track graph alone, which Create keeps for the whole world, so it loads no chunk.
 */
public final class Crossing {
    private final Train train;
    private final TrackGraph graph;
    private final GlobalStation station;
    /** Where each of the train's wheel points goes, from the front to the back. */
    private final List<TravellingPoint> places;

    private Crossing(Train train, TrackGraph graph, GlobalStation station, List<TravellingPoint> places) {
        this.train = train;
        this.graph = graph;
        this.station = station;
        this.places = places;
    }

    /** The way there, or null if the track behind that station is too short for the train or another train is on it. */
    public static @Nullable Crossing to(MinecraftServer server, Train train, TrackGraph graph, GlobalStation station) {
        Train there = station.getImminentTrain();
        if (station.assembling || there != null && there != train)
            return null;
        List<TravellingPoint> places = places(train, graph, station);
        return places == null || taken(server, train, graph, places) ? null : new Crossing(train, graph, station, places);
    }

    private static @Nullable List<TravellingPoint> places(Train train, TrackGraph graph, GlobalStation station) {
        TrackNode back = graph.locateNode(station.edgeLocation.getFirst()), front = graph.locateNode(station.edgeLocation.getSecond());
        TrackEdge edge = back == null || front == null ? null : graph.getConnectionsFrom(back).get(front);
        if (edge == null)
            return null;
        List<Double> gaps = new ArrayList<>();
        train.forEachTravellingPointBackwards((point, gap) -> gaps.add(gap));
        TravellingPoint probe = new TravellingPoint(back, front, edge, station.position, false);
        TravellingPoint.ITrackSelector straight = probe.steer(TravellingPoint.SteerDirection.NONE, front.getNormal());
        List<TravellingPoint> places = new ArrayList<>();
        places.add(copy(probe));
        for (int i = gaps.size() - 1; i > 0; i--) {
            probe.travel(graph, -gaps.get(i), straight, probe.ignoreEdgePoints(), probe.ignoreTurns(), portal -> true);
            if (probe.blocked)
                return null;
            places.add(copy(probe));
        }
        return places;
    }

    private static TravellingPoint copy(TravellingPoint point) {
        return new TravellingPoint(point.node1, point.node2, point.edge, point.position, false);
    }

    private static boolean taken(MinecraftServer server, Train train, TrackGraph graph, List<TravellingPoint> places) {
        ResourceKey<Level> dimension = places.getFirst().node1.getLocation().dimension;
        TrackGraph home = train.graph;
        // it looks for other trains only on the graph this one is on
        train.graph = graph;
        try {
            for (int i = 1; i < places.size(); i++)
                if (train.findCollidingTrain(server.overworld(), places.get(i - 1).getPosition(graph), places.get(i).getPosition(graph), dimension) != null)
                    return true;
            return false;
        } finally {
            train.graph = home;
        }
    }

    /** Where each wagon that is loaded here will stand there. */
    public List<WagonPlace> stands() {
        List<WagonPlace> stands = new ArrayList<>();
        Iterator<TravellingPoint> next = places.iterator();
        for (Carriage carriage : train.carriages) {
            Vec3 first = next.next().getPosition(graph), second = next.next().getPosition(graph), anchor = first.lerp(second, 0.5);
            if (carriage.isOnTwoBogeys()) {
                first = anchor;
                second = next.next().getPosition(graph).lerp(next.next().getPosition(graph), 0.5);
            }
            CarriageContraptionEntity wagon = carriage.anyAvailableEntity();
            if (wagon != null)
                stands.add(WagonPlace.standing(wagon, anchor, first, second));
        }
        return stands;
    }

    /** Takes it there, and says which players came along. */
    public List<ServerPlayer> go(MinecraftServer server) {
        List<Rider> riders = new ArrayList<>();
        for (Carriage carriage : train.carriages)
            carriage.forEachPresentEntity(entity -> {
                for (Entity passenger : entity.getPassengers())
                    if (passenger instanceof ServerPlayer player)
                        riders.add(new Rider(player, carriage, entity.yaw));
                ((DimensionalCarriageEntityInvoker) carriage.getDimensional(entity.level())).create_elsewhere$removeAndSaveEntity(entity, true);
            });
        if (train.navigation.destination != null)
            train.navigation.cancelNavigation();
        train.leaveStation();
        train.navigation.waitingForSignal = null;
        train.occupiedSignalBlocks.clear();
        train.reservedSignalBlocks.clear();
        train.speed = 0;
        train.cancelStall();
        train.graph = graph;
        Iterator<TravellingPoint> next = places.iterator();
        train.forEachTravellingPoint(point -> {
            TravellingPoint place = next.next();
            point.node1 = place.node1;
            point.node2 = place.node2;
            point.edge = place.edge;
            point.position = place.position;
        });
        train.carriages.forEach(Carriage::updateContraptionAnchors);
        train.collectInitiallyOccupiedSignalBlocks();
        station.nearestTrain = new WeakReference<>(train);
        train.arriveAt(station);
        ServerLevel level = server.getLevel(places.getFirst().node1.getLocation().dimension);
        for (Rider rider : riders)
            rider.follow(level);
        return riders.stream().map(Rider::player).toList();
    }

    /** A player in a wagon. Create seats them again by itself once the wagon is there and they are in its dimension. */
    private record Rider(ServerPlayer player, Carriage carriage, float yaw) {
        void follow(ServerLevel level) {
            Carriage.DimensionalCarriageEntity wagon = carriage.getDimensional(level);
            Vec3 at = wagon.positionAnchor, along = wagon.rotationAnchors.getFirst().subtract(wagon.rotationAnchors.getSecond());
            float turned = (float) (Mth.atan2(along.z, along.x) * Mth.RAD_TO_DEG) + 180 - yaw;
            player.teleportTo(level, at.x, at.y + 1, at.z, Set.of(), player.getYRot() + turned, player.getXRot(), true);
            player.setPortalCooldown();
        }
    }
}
