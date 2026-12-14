package io.github.soryyyn.elsewhere.flight;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.mojang.serialization.Codec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.PortDirectory;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Every Wax Drone out of its port, saved with the world, and the server tick that moves them along. A leg of a
 * flight is a takeoff, a timer, and a landing, flown as {@link FlightPath}s at the drone's own speed: on a short leg the
 * two meet in the sky and the drone is seen all the way, on a long one it goes out of sight in between. The drone is only
 * spawned (as a {@link WaxDrone}) for takeoff and landing, and only where the chunk is loaded. Arriving at an
 * unloaded port loads its chunk for a moment, so deliveries never wait for a player to be there.
 */
public class DroneFlights extends SavedData {

    /** How many ticks before a drone gets to a port that port opens its hatch. */
    private static final int HATCH_LEAD_TICKS = 12;
    /** How high over another port's hatch a drone hovers to drop a stack in, in blocks. */
    private static final double DROP_HEIGHT = 0.9;

    private static final Codec<DroneFlights> CODEC =
        DroneFlight.CODEC.listOf().xmap(DroneFlights::new, flights -> List.copyOf(flights.flights.values()));
    private static final SavedDataType<DroneFlights> TYPE =
        new SavedDataType<>(CreateElsewhere.asResource("drone_flights"), DroneFlights::new, CODEC, null);

    private final Map<UUID, DroneFlight> flights = new LinkedHashMap<>();

    public DroneFlights() {
    }

    private DroneFlights(List<DroneFlight> flights) {
        flights.forEach(flight -> this.flights.put(flight.id, flight));
    }

    public static DroneFlights get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> get(server).tick(server));
    }

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    /** Sends a drone from {@code port} with one stack, {@code cargo}, addressed to {@code address}. */
    public void launch(ServerLevel level, DroneportBlockEntity port, ItemStack cargo, String address,
        DroneRoutes.Route route, int ticks) {
        long now = now(level.getServer());
        DroneFlight flight = new DroneFlight(UUID.randomUUID(), cargo, address, port.globalPos(), port.modules(),
            route.port(), route.player(), level.dimension(), port.launchPoint(), false, now, now + ticks);
        start(level, port, flight, now);
    }

    /**
     * Plans the first leg now: the flight takes at least as long as the drone needs to fly it. The port opens its hatch
     * and lifts the drone out on its pad (its renderer, on the same clock as the drone's path).
     */
    private void start(ServerLevel level, DroneportBlockEntity port, DroneFlight flight, long now) {
        Curves curves = curves(level.getServer(), flight);
        flight.end = Math.max(flight.end, now + curves.naturalTicks());
        flight.leg = time(level.getServer(), flight, curves, now);
        flights.put(flight.id, flight);
        port.signal(DroneportBlockEntity.EVENT_LAUNCH, 0);
        setDirty();
    }

    /**
     * Sends a drone from {@code port} to the packager at {@code packager}, away from any port, to pick up one stack of
     * the package waiting there.
     */
    public void launchFetch(ServerLevel level, DroneportBlockEntity port, GlobalPos packager, int ticks) {
        long now = now(level.getServer());
        DroneFlight flight = new DroneFlight(UUID.randomUUID(), ItemStack.EMPTY, "", port.globalPos(), port.modules(),
            null, null, level.dimension(), port.launchPoint(), false, now, now + ticks);
        flight.pickup = packager;
        start(level, port, flight, now);
    }

    /** How many drones are on their way to pick up at the packager at {@code packager}. */
    public int fetching(GlobalPos packager) {
        int count = 0;
        for (DroneFlight flight : flights.values())
            if (packager.equals(flight.pickup))
                count++;
        return count;
    }

    /** Where a drone lands to pick up at a packager: on top of it. */
    public static Vec3 pickupPoint(BlockPos packager) {
        return Vec3.atBottomCenterOf(packager).add(0, 1.1, 0);
    }

    /** The flights of drones living in the port at {@code home}. */
    public List<DroneFlight> from(GlobalPos home) {
        List<DroneFlight> found = new ArrayList<>();
        for (DroneFlight flight : flights.values())
            if (flight.home.equals(home))
                found.add(flight);
        return found;
    }

    public int size() {
        return flights.size();
    }

    private void tick(MinecraftServer server) {
        if (flights.isEmpty())
            return;
        long now = now(server);
        for (DroneFlight flight : List.copyOf(flights.values())) {
            try {
                tick(server, flight, now);
            } catch (RuntimeException e) {
                CreateElsewhere.LOGGER.error("Drone flight {} failed, sending the drone home", flight.id, e);
                hide(server, flight);
                flights.remove(flight.id);
                landHome(server, flight);
                setDirty();
            }
        }
    }

    private void tick(MinecraftServer server, DroneFlight flight, long now) {
        if (flight.waiting()) {
            waiting(server, flight, now);
            return;
        }
        long sinceStart = now - flight.start;
        long untilEnd = flight.end - now;
        if (untilEnd <= 0) {
            arrive(server, flight, now);
            return;
        }
        if (!flight.hatchCalled && untilEnd <= HATCH_LEAD_TICKS)
            callHatch(server, flight, (int) untilEnd);
        Leg leg = leg(server, flight, now);
        if (sinceStart < leg.takeoffTicks)
            takeoff(server, flight, leg);
        else if (untilEnd > leg.landingTicks)
            hide(server, flight);
        else
            landing(server, flight, leg, now);
    }

    /**
     * How a leg is flown: its takeoff and landing, timed to fit it. The landing is null if where it ends isn't known
     * yet (a player who isn't online); it's planned once the drone gets there. A leg flown in sight all the way is one
     * curve: the takeoff, for the whole leg.
     */
    record Leg(FlightPath takeoff, @Nullable FlightPath landing, int takeoffTicks, int landingTicks) {
    }

    /** The curves of a leg, not yet timed. */
    private record Curves(FlightPath takeoff, @Nullable FlightPath landing, boolean whole) {
        int naturalTicks() {
            if (whole)
                return takeoff.naturalTicks();
            return takeoff.naturalTicks() + (landing != null ? landing.naturalTicks() : takeoff.naturalTicks());
        }
    }

    private Leg leg(MinecraftServer server, DroneFlight flight, long now) {
        if (flight.leg != null)
            return flight.leg;
        return flight.leg = time(server, flight, curves(server, flight), now);
    }

    /** Plans the curves of the current leg of {@code flight}, clear of what is built if the drone can. */
    private Curves curves(MinecraftServer server, DroneFlight flight) {
        Destination destination = destination(server, flight);
        Vec3 heading = heading(server, flight);
        int side = side(flight);
        double vary = vary(flight);
        int shared = sharedFlags(flight, destination);
        // out of its port, unless the drone is already out: at a player or packager it just left. One that went out of
        // sight on the way and turns back comes into sight again where it starts, not out of a port
        int takeoffFlags = (flight.visual == null ? flight.returning ? FlightPath.FADE_IN : FlightPath.FROM_PORT : 0)
            | shared;
        int follow = destination != null && destination.player != null ? destination.player.getId() : -1;
        ServerLevel from = server.getLevel(flight.fromDimension);
        if (from == null)
            from = server.overworld();
        boolean meet = destination != null && destination.level == from
            && destination.pos.subtract(flight.from).horizontalDistance() <= 2 * FlightPlanner.MAX_REACH;
        if (meet)
            return new Curves(FlightPlanner.meeting(from, flight.from, destination.pos, side, vary,
                takeoffFlags | landingFlags(flight, destination), follow), null, true);
        FlightPath takeoff = FlightPlanner.takeoff(from, flight.from, heading, side, vary, takeoffFlags);
        FlightPath landing = destination == null ? null : landingCurve(flight, destination, heading, side);
        return new Curves(takeoff, landing, false);
    }

    private FlightPath landingCurve(DroneFlight flight, Destination destination, Vec3 heading, int side) {
        return FlightPlanner.landing(destination.level, destination.pos, heading, side, vary(flight),
            landingFlags(flight, destination) | sharedFlags(flight, destination),
            destination.player == null ? -1 : destination.player.getId());
    }

    /** Times the curves of a leg to fit it: they share it out if there is too little time, or if it is one curve. */
    private Leg time(MinecraftServer server, DroneFlight flight, Curves curves, long now) {
        int total = (int) (flight.end - flight.start);
        ServerLevel from = server.getLevel(flight.fromDimension);
        long fromTime = from == null ? now : from.getGameTime();
        if (curves.whole())
            return new Leg(curves.takeoff().timed(fromTime - (now - flight.start), total), null, total, 0);
        int wantTakeoff = curves.takeoff().naturalTicks();
        int wantLanding = curves.landing() != null ? curves.landing().naturalTicks() : wantTakeoff;
        int takeoffTicks = wantTakeoff, landingTicks = wantLanding;
        if (wantTakeoff + wantLanding > total) {
            takeoffTicks = Math.round(total * wantTakeoff / (float) (wantTakeoff + wantLanding));
            landingTicks = total - takeoffTicks;
        }
        FlightPath takeoff = curves.takeoff().timed(fromTime - (now - flight.start), takeoffTicks);
        FlightPath landing = curves.landing();
        if (landing != null) {
            Destination destination = destination(server, flight);
            long toTime = destination == null ? fromTime : destination.level.getGameTime();
            landing = landing.timed(toTime - (now - (flight.end - landingTicks)), landingTicks);
        }
        return new Leg(takeoff, landing, takeoffTicks, landingTicks);
    }

    /**
     * Only its own port takes the drone in: at another it hovers over the hatch, drops the stack in and turns back. At a
     * player it flies to its own place in front of them, where it then waits: drones to the same player don't end up in
     * one spot.
     */
    private int landingFlags(DroneFlight flight, Destination destination) {
        if (flight.returning)
            return FlightPath.INTO_PORT;
        if (destination.player != null) {
            if (flight.waitSlot < 0)
                flight.waitSlot = freeSlot(flight);
            return FlightPath.slotFlags(flight.waitSlot);
        }
        return flight.targetPort != null && flight.pickup == null ? FlightPath.AT_PORT : 0;
    }

    /**
     * The port this leg ends at opens its hatch, {@code ticks} before the drone gets there: its own to take it in, or
     * another to take the stack it drops. Only if the port is loaded (nobody sees it otherwise), and not if the drone
     * won't come in: a blocked hatch (its own drone melts through), or another port that takes nothing.
     */
    private void callHatch(MinecraftServer server, DroneFlight flight, int ticks) {
        flight.hatchCalled = true;
        GlobalPos at = flight.returning ? flight.home : flight.pickup == null ? flight.targetPort : null;
        ServerLevel level = at == null ? null : server.getLevel(at.dimension());
        if (level == null || !level.isLoaded(at.pos())
            || !(level.getBlockEntity(at.pos()) instanceof DroneportBlockEntity port))
            return;
        if (flight.returning ? port.hatchBlocked() : !port.acceptsPackages())
            return;
        port.signal(flight.returning ? DroneportBlockEntity.EVENT_OPEN_HOME : DroneportBlockEntity.EVENT_OPEN_DROP,
            ticks);
    }

    // ---- where the drone is ----

    /** Where the current leg ends: on its own port's hatch, over another port's, or in front of the player. */
    private record Destination(ServerLevel level, Vec3 pos, @Nullable ServerPlayer player) {
    }

    private @Nullable Destination destination(MinecraftServer server, DroneFlight flight) {
        if (flight.returning)
            return port(server, flight.home);
        if (flight.pickup != null) {
            ServerLevel level = server.getLevel(flight.pickup.dimension());
            return level == null ? null : new Destination(level, pickupPoint(flight.pickup.pos()), null);
        }
        if (flight.targetPort != null) {
            Destination port = port(server, flight.targetPort);
            return port == null ? null : new Destination(port.level, port.pos.add(0, DROP_HEIGHT, 0), null);
        }
        ServerPlayer player = flight.targetPlayer == null ? null : server.getPlayerList().getPlayer(flight.targetPlayer);
        if (player == null || player.isSpectator() || player.isRemoved())
            return null;
        ServerLevel level = player.level();
        FlightTimes.Trip trip = FlightTimes.plan(flight.fromDimension, flight.from, level.dimension(), player.position())
            .toPlayer();
        if (!trip.flyableWith(flight.modules))
            return null;
        return new Destination(level, FlightPath.hoverPoint(player), player);
    }

    private static @Nullable Destination port(MinecraftServer server, GlobalPos pos) {
        ServerLevel level = server.getLevel(pos.dimension());
        if (level == null)
            return null;
        Vec3 top = Vec3.atBottomCenterOf(pos.pos()).add(0, 1.1, 0);
        if (level.isLoaded(pos.pos()) && level.getBlockEntity(pos.pos()) instanceof DroneportBlockEntity port)
            top = port.launchPoint();
        return new Destination(level, top, null);
    }

    /** The way the drone flies this leg, flat: towards its destination, or a fixed way per drone between dimensions. */
    private Vec3 heading(MinecraftServer server, DroneFlight flight) {
        if (flight.heading != null)
            return flight.heading;
        Destination destination = destination(server, flight);
        Vec3 heading = null;
        if (destination != null && destination.level.dimension() == flight.fromDimension) {
            Vec3 flat = destination.pos.subtract(flight.from).multiply(1, 0, 1);
            if (flat.lengthSqr() > 1)
                heading = flat.normalize();
        }
        if (heading == null) {
            double angle = (flight.id.getLeastSignificantBits() & 0xFFFF) / 65536.0 * Math.PI * 2;
            heading = new Vec3(Math.sin(angle), 0, Math.cos(angle));
        }
        return flight.heading = heading;
    }

    private void takeoff(MinecraftServer server, DroneFlight flight, Leg leg) {
        ServerLevel level = server.getLevel(flight.fromDimension);
        if (level != null)
            show(level, flight, leg.takeoff);
    }

    private void landing(MinecraftServer server, DroneFlight flight, Leg leg, long now) {
        Destination destination = destination(server, flight);
        if (destination == null) {
            hide(server, flight);
            return;
        }
        FlightPath landing = leg.landing;
        if (landing == null || landing.has(FlightPath.OTHER_WORLD) != (destination.level.dimension() != flight.fromDimension)) {
            // planned before it knew where it lands (or the player went to another world): from the sky
            Vec3 heading = heading(server, flight);
            int side = side(flight);
            landing = landingCurve(flight, destination, heading, side).timed(destination.level.getGameTime() - (now - (flight.end - leg.landingTicks)),
                leg.landingTicks);
            flight.leg = new Leg(leg.takeoff, landing, leg.takeoffTicks, leg.landingTicks);
        }
        show(destination.level, flight, landing);
    }

    /**
     * How a drone's shape differs from the next one's, always the same for it: 0.85 to 1.15 times as high and as far
     * out of sight, the swoop narrower the higher it flies. Drones sent together don't fly one line.
     */
    static double vary(DroneFlight flight) {
        return 0.85 + 0.3 * ((flight.id.getLeastSignificantBits() >>> 20) & 0xFFFF) / 0xFFFF;
    }

    /** Which way a drone curves: its own, always the same. */
    private static int side(DroneFlight flight) {
        return (flight.id.getMostSignificantBits() & 1) == 0 ? 1 : -1;
    }

    /** What takeoff and landing of a leg share: another dimension, the wings it needs, the coats it wears. */
    private static int sharedFlags(DroneFlight flight, @Nullable Destination destination) {
        ResourceKey<Level> to = destination == null ? flight.fromDimension : destination.level.dimension();
        int flags = FlightPath.coats(flight.fromDimension, to);
        if (to != flight.fromDimension)
            flags |= FlightPath.OTHER_WORLD;
        int needs = FlightTimes.plan(flight.fromDimension, flight.from, to,
            destination == null ? flight.from : destination.pos).needs();
        if (PortModule.BLAZE_MODULE.in(needs))
            flags |= FlightPath.FIRE;
        if (PortModule.CHORUS_MODULE.in(needs))
            flags |= FlightPath.GRAVITY;
        return flags;
    }

    private void show(ServerLevel level, DroneFlight flight, FlightPath path) {
        Vec3 pos = path.at(level, path.progress(level.getGameTime(), 0));
        if (!level.isPositionEntityTicking(BlockPos.containing(pos))) {
            hide(level.getServer(), flight);
            return;
        }
        WaxDrone drone = null;
        if (flight.visual != null && level.dimension() == flight.visualDimension
            && level.getEntity(flight.visual) instanceof WaxDrone existing && !existing.isRemoved())
            drone = existing;
        if (drone == null) {
            hide(level.getServer(), flight);
            drone = ElsewhereEntityTypes.WAX_DRONE.create(level, EntitySpawnReason.EVENT);
            if (drone == null)
                return;
            drone.setCargo(flight.cargo);
            drone.snapTo(pos.x, pos.y, pos.z, 0, 0);
            level.addFreshEntity(drone);
            flight.visual = drone.getUUID();
            flight.visualDimension = level.dimension();
        }
        drone.fly(path, level.getGameTime());
    }

    private void hide(MinecraftServer server, DroneFlight flight) {
        if (flight.visual == null)
            return;
        ServerLevel level = flight.visualDimension == null ? null : server.getLevel(flight.visualDimension);
        if (level != null && level.getEntity(flight.visual) instanceof WaxDrone drone)
            drone.discard();
        flight.visual = null;
        flight.visualDimension = null;
    }

    // ---- arriving ----

    private void arrive(MinecraftServer server, DroneFlight flight, long now) {
        if (flight.returning) {
            hide(server, flight);
            flights.remove(flight.id);
            landHome(server, flight);
            setDirty();
            return;
        }
        if (flight.pickup != null) {
            pickUp(server, flight, now);
            return;
        }
        Destination destination = destination(server, flight);
        if (destination != null && destination.player != null && !flight.cargo.isEmpty()) {
            startWaiting(server, flight, destination, now);
            return;
        }
        if (destination == null)
            turnedBack(server, flight);
        if (destination != null)
            deliver(flight, destination);
        // turn around: the same drone flies off from right where it dropped the stack (on top of a port, or in front
        // of the player); out of sight if it never got there
        ResourceKey<Level> here = destination == null ? flight.fromDimension : destination.level.dimension();
        Vec3 herePos = destination == null ? flight.from : destination.pos;
        if (destination == null)
            hide(server, flight);
        else
            showCargo(destination.level, flight);
        flyHome(server, flight, here, herePos, now);
    }

    // ---- waiting for the player to take the stack ----

    /** The drone is at the player: it hovers in front of them until they take the stack, or it gives it to them. */
    private void startWaiting(MinecraftServer server, DroneFlight flight, Destination destination, long now) {
        flight.waitUntil = now + ElsewhereConfig.PLAYER_WAIT_TICKS;
        flight.fromDimension = destination.level.dimension();
        flight.from = destination.pos;
        destination.player.sendOverlayMessage(Component.translatable("create_elsewhere.flight.waiting",
            flight.cargo.getCount(), flight.cargo.getHoverName()));
        setDirty();
        waiting(server, flight, now);
    }

    /**
     * A drone waiting for the player: it follows them around; after them through a portal if it can fly there, home with
     * the stack if they left for where it can't or left the game; and it gives them the stack once it has waited long
     * enough.
     */
    private void waiting(MinecraftServer server, DroneFlight flight, long now) {
        Destination destination = destination(server, flight);
        if (destination == null || destination.player == null) {
            Vec3 here = waitingAt(server, flight);
            flight.waitUntil = 0;
            turnedBack(server, flight);
            hide(server, flight);
            flyHome(server, flight, flight.fromDimension, here, now);
            return;
        }
        if (destination.level.dimension() != flight.fromDimension) {
            // after them, from where it waited: it arrives (and waits) again
            Vec3 here = waitingAt(server, flight);
            flight.waitUntil = 0;
            FlightTimes.Trip on = FlightTimes.plan(flight.fromDimension, here, destination.level.dimension(),
                destination.pos).toPlayer();
            flight.from = here;
            flight.heading = null;
            flight.leg = null;
            flight.start = now;
            flight.end = now + on.ticks();
            setDirty();
            return;
        }
        if (now >= flight.waitUntil) {
            handOver(server, flight, destination, now);
            return;
        }
        if (flight.waitSlot < 0)
            flight.waitSlot = freeSlot(flight);
        long start = destination.level.getGameTime() - (now - (flight.waitUntil - ElsewhereConfig.PLAYER_WAIT_TICKS));
        ResourceKey<Level> here = destination.level.dimension();
        show(destination.level, flight, FlightPath.waiting(flight.from, start, ElsewhereConfig.PLAYER_WAIT_TICKS,
            FlightPath.coats(here, here), flight.waitSlot, destination.player.getId()));
    }

    /** The first place in front of the player no other drone flying to or waiting for them has. */
    private int freeSlot(DroneFlight flight) {
        int slot = 0;
        boolean taken = true;
        while (taken) {
            taken = false;
            for (DroneFlight other : flights.values())
                if (other != flight && !other.returning && other.waitSlot == slot
                    && Objects.equals(other.targetPlayer, flight.targetPlayer)) {
                    taken = true;
                    slot++;
                    break;
                }
        }
        return slot;
    }

    /** Where the waiting drone is now: the drone seen, or where it arrived. */
    private Vec3 waitingAt(MinecraftServer server, DroneFlight flight) {
        ServerLevel level = flight.visualDimension == null ? null : server.getLevel(flight.visualDimension);
        if (level != null && flight.visual != null && level.getEntity(flight.visual) instanceof WaxDrone drone)
            return drone.position();
        return flight.from;
    }

    /** The player gets the stack (in their inventory, or at their feet if it is full) and the drone flies home. */
    private void handOver(MinecraftServer server, DroneFlight flight, Destination destination, long now) {
        Vec3 here = waitingAt(server, flight);
        flight.waitUntil = 0;
        flight.waitSlot = -1;
        deliver(flight, destination);
        showCargo(destination.level, flight);
        flyHome(server, flight, destination.level.dimension(), here, now);
    }

    /**
     * {@code player} takes the stack from {@code drone} with an empty hand; sneaking, from every drone waiting for them.
     * Whether a drone was waiting for them.
     */
    public boolean collect(ServerPlayer player, WaxDrone drone) {
        MinecraftServer server = player.level().getServer();
        long now = now(server);
        boolean any = false;
        for (DroneFlight flight : List.copyOf(flights.values())) {
            if (!flight.waiting() || !player.getUUID().equals(flight.targetPlayer)
                || !player.isShiftKeyDown() && !drone.getUUID().equals(flight.visual))
                continue;
            Destination destination = destination(server, flight);
            if (destination == null || destination.player != player)
                continue;
            handOver(server, flight, destination, now);
            any = true;
        }
        return any;
    }

    /**
     * At a packager away from any port: takes one stack of the package waiting there (the rest waits for the next
     * drone) and flies it straight on. If its port can't send it there, the drone takes it home and the port sends it on.
     */
    private void pickUp(MinecraftServer server, DroneFlight flight, long now) {
        GlobalPos at = flight.pickup;
        flight.pickup = null;
        ServerLevel level = server.getLevel(at.dimension());
        Vec3 top = pickupPoint(at.pos());
        if (level == null) {
            flyHome(server, flight, flight.fromDimension, flight.from, now);
            return;
        }
        level.getChunk(at.pos());
        ItemStack box = level.getBlockEntity(at.pos()) instanceof PackagerBlockEntity packager
            && PackageItem.isPackage(packager.heldBox) ? packager.heldBox.copy() : ItemStack.EMPTY;
        if (box.isEmpty()) {
            flyHome(server, flight, at.dimension(), top, now);
            return;
        }
        PackagerBlockEntity packager = (PackagerBlockEntity) level.getBlockEntity(at.pos());
        flight.address = PackageItem.getAddress(box);
        flight.cargo = DroneportBlockEntity.takeStack(box);
        if (box.isEmpty())
            packager.inventory.extract(PackageItem::isPackage);
        else {
            packager.heldBox = box;
            packager.notifyUpdate();
        }
        // it grabs the stack
        level.playSound(null, at.pos(), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, 1.6f);
        showCargo(level, flight);
        DroneRoutes.Route route = DroneRoutes.resolve(server, at, flight.modules, flight.address);
        FlightTimes.Trip on = route == null ? null : route.trip(at.dimension(), top);
        if (on == null || !on.flyableWith(flight.modules)) {
            flyHome(server, flight, at.dimension(), top, now);
            return;
        }
        flight.targetPort = route.port();
        flight.targetPlayer = route.player();
        flight.fromDimension = at.dimension();
        flight.from = top;
        flight.heading = null;
        flight.leg = null;
        flight.hatchCalled = false;
        flight.start = now;
        flight.end = now + on.ticks();
        setDirty();
    }

    private void showCargo(ServerLevel level, DroneFlight flight) {
        if (flight.visual != null && level.getEntity(flight.visual) instanceof WaxDrone drone)
            drone.setCargo(flight.cargo);
    }

    /** Tells the player a drone could not follow them (they went where it can't fly, or out of the game). */
    private static void turnedBack(MinecraftServer server, DroneFlight flight) {
        ServerPlayer player = flight.targetPlayer == null ? null : server.getPlayerList().getPlayer(flight.targetPlayer);
        if (player != null && !flight.cargo.isEmpty())
            player.sendSystemMessage(Component.translatable("create_elsewhere.flight.turned_back")
                .withStyle(ChatFormatting.GOLD));
    }

    private void flyHome(MinecraftServer server, DroneFlight flight, ResourceKey<Level> here, Vec3 herePos, long now) {
        Destination home = port(server, flight.home);
        Vec3 homePos = home == null ? Vec3.atCenterOf(flight.home.pos()) : home.pos;
        FlightTimes.Trip back = FlightTimes.plan(here, herePos, flight.home.dimension(), homePos);
        flight.returning = true;
        flight.fromDimension = here;
        flight.from = herePos;
        flight.heading = null;
        flight.leg = null;
        flight.hatchCalled = false;
        flight.start = now;
        flight.end = now + back.ticks();
        setDirty();
    }

    /** Hands the cargo over: what doesn't fit stays with the drone, which takes it back home. */
    private void deliver(DroneFlight flight, Destination destination) {
        if (destination.player != null) {
            ServerPlayer player = destination.player;
            ItemStack stack = flight.cargo.copy();
            if (!player.getInventory().add(stack) || !stack.isEmpty())
                player.spawnAtLocation(player.level(), stack);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f,
                1.4f);
            flight.cargo = ItemStack.EMPTY;
            return;
        }
        GlobalPos target = flight.targetPort;
        ServerLevel level = destination.level;
        level.getChunk(target.pos());
        if (!(level.getBlockEntity(target.pos()) instanceof DroneportBlockEntity port)) {
            PortDirectory.get(level.getServer()).remove(target);
            return;
        }
        ItemStack dropped = flight.cargo.copy();
        flight.cargo = port.receive(flight.cargo);
        // the drone lets go and the stack falls in through the hatch
        if (flight.cargo.getCount() < dropped.getCount())
            port.dropIn(dropped);
    }

    /**
     * The drone is back: into its port with whatever it couldn't deliver, which the port sends again. With the port gone
     * (or every drone slot taken), the drone and its cargo drop where the port was.
     */
    private static void landHome(MinecraftServer server, DroneFlight flight) {
        ServerLevel level = server.getLevel(flight.home.dimension());
        if (level == null)
            level = server.overworld();
        BlockPos pos = flight.home.pos();
        level.getChunk(pos);
        DroneportBlockEntity port = level.getBlockEntity(pos) instanceof DroneportBlockEntity found ? found : null;
        if (port != null && port.landDrone())
            port.signal(DroneportBlockEntity.EVENT_LANDED, 0);
        else
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                new ItemStack(ElsewhereItems.WAX_DRONE));
        if (flight.cargo.isEmpty())
            return;
        if (port != null)
            port.takeBack(flight.cargo, flight.address);
        else
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, flight.cargo);
    }
}
