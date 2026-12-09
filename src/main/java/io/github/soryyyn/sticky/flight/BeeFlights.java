package io.github.soryyyn.sticky.flight;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import io.github.soryyyn.sticky.StickyConfig;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.mojang.serialization.Codec;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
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
 * Every Mechanical Bee out of its hive, saved with the world, and the server tick that moves them along. A leg of a
 * flight is a takeoff, a timer, and a landing, flown as {@link FlightPath}s at the bee's own speed: on a short leg the
 * two meet in the sky and the bee is seen all the way, on a long one it goes out of sight in between. The bee is only
 * spawned (as a {@link CourierBee}) for takeoff and landing, and only where the chunk is loaded. Arriving at an
 * unloaded hive loads its chunk for a moment, so deliveries never wait for a player to be there.
 */
public class BeeFlights extends SavedData {

    private static final Codec<BeeFlights> CODEC =
        BeeFlight.CODEC.listOf().xmap(BeeFlights::new, flights -> List.copyOf(flights.flights.values()));
    private static final SavedDataType<BeeFlights> TYPE =
        new SavedDataType<>(CreateSticky.asResource("bee_flights"), BeeFlights::new, CODEC, null);

    private final Map<UUID, BeeFlight> flights = new LinkedHashMap<>();

    public BeeFlights() {
    }

    private BeeFlights(List<BeeFlight> flights) {
        flights.forEach(flight -> this.flights.put(flight.id, flight));
    }

    public static BeeFlights get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> get(server).tick(server));
    }

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    /** Sends a bee from {@code hive} with one stack, {@code cargo}, addressed to {@code address}. */
    public void launch(ServerLevel level, ApiaryBlockEntity hive, ItemStack cargo, String address,
        BeeRoutes.Route route, int ticks) {
        long now = now(level.getServer());
        BeeFlight flight = new BeeFlight(UUID.randomUUID(), cargo, address, hive.globalPos(), hive.upgrades(),
            route.hive(), route.player(), level.dimension(), hive.launchPoint(), false, now, now + ticks);
        start(level, hive, flight, now);
    }

    /** Plans the first leg now: the flight takes at least as long as the bee needs to fly it. */
    private void start(ServerLevel level, ApiaryBlockEntity hive, BeeFlight flight, long now) {
        Curves curves = curves(level.getServer(), flight);
        flight.end = Math.max(flight.end, now + curves.naturalTicks());
        flight.leg = time(level.getServer(), flight, curves, now);
        flights.put(flight.id, flight);
        level.playSound(null, hive.getBlockPos(), SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 1, 1);
        setDirty();
    }

    /**
     * Sends a bee from {@code hive} to the packager at {@code packager}, away from any hive, to pick up one stack of
     * the package waiting there.
     */
    public void launchFetch(ServerLevel level, ApiaryBlockEntity hive, GlobalPos packager, int ticks) {
        long now = now(level.getServer());
        BeeFlight flight = new BeeFlight(UUID.randomUUID(), ItemStack.EMPTY, "", hive.globalPos(), hive.upgrades(),
            null, null, level.dimension(), hive.launchPoint(), false, now, now + ticks);
        flight.pickup = packager;
        start(level, hive, flight, now);
    }

    /** How many bees are on their way to pick up at the packager at {@code packager}. */
    public int fetching(GlobalPos packager) {
        int count = 0;
        for (BeeFlight flight : flights.values())
            if (packager.equals(flight.pickup))
                count++;
        return count;
    }

    /** Where a bee lands to pick up at a packager: on top of it. */
    public static Vec3 pickupPoint(BlockPos packager) {
        return Vec3.atBottomCenterOf(packager).add(0, 1.1, 0);
    }

    /** The flights of bees living in the hive at {@code home}. */
    public List<BeeFlight> from(GlobalPos home) {
        List<BeeFlight> found = new ArrayList<>();
        for (BeeFlight flight : flights.values())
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
        for (BeeFlight flight : List.copyOf(flights.values())) {
            try {
                tick(server, flight, now);
            } catch (RuntimeException e) {
                CreateSticky.LOGGER.error("Bee flight {} failed, sending the bee home", flight.id, e);
                hide(server, flight);
                flights.remove(flight.id);
                landHome(server, flight);
                setDirty();
            }
        }
    }

    private void tick(MinecraftServer server, BeeFlight flight, long now) {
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
     * yet (a player who isn't online); it's planned once the bee gets there. A leg flown in sight all the way is one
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

    private Leg leg(MinecraftServer server, BeeFlight flight, long now) {
        if (flight.leg != null)
            return flight.leg;
        return flight.leg = time(server, flight, curves(server, flight), now);
    }

    /** Plans the curves of the current leg of {@code flight}, clear of what is built if the bee can. */
    private Curves curves(MinecraftServer server, BeeFlight flight) {
        Destination destination = destination(server, flight);
        Vec3 heading = heading(server, flight);
        int side = side(flight);
        double vary = vary(flight);
        int shared = sharedFlags(flight, destination);
        // out of a hive, unless the bee is already out: at a player or packager it just left
        int takeoffFlags = (flight.visual == null ? FlightPath.FROM_HIVE : 0) | shared;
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

    private FlightPath landingCurve(BeeFlight flight, Destination destination, Vec3 heading, int side) {
        return FlightPlanner.landing(destination.level, destination.pos, heading, side, vary(flight),
            landingFlags(flight, destination) | sharedFlags(flight, destination),
            destination.player == null ? -1 : destination.player.getId());
    }

    /** Times the curves of a leg to fit it: they share it out if there is too little time, or if it is one curve. */
    private Leg time(MinecraftServer server, BeeFlight flight, Curves curves, long now) {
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
     * Only its own hive takes the bee in: at another it drops the stack off on top and turns back. At a player it
     * flies to its own place in front of them, where it then waits: bees to the same player don't end up in one spot.
     */
    private int landingFlags(BeeFlight flight, Destination destination) {
        if (flight.returning)
            return FlightPath.INTO_HIVE;
        if (destination.player != null) {
            if (flight.waitSlot < 0)
                flight.waitSlot = freeSlot(flight);
            return FlightPath.slotFlags(flight.waitSlot);
        }
        return 0;
    }

    // ---- where the bee is ----

    /** Where the current leg ends: the hive's top, or just above the player's head. */
    private record Destination(ServerLevel level, Vec3 pos, @Nullable ServerPlayer player) {
    }

    private @Nullable Destination destination(MinecraftServer server, BeeFlight flight) {
        if (flight.returning)
            return hive(server, flight.home);
        if (flight.pickup != null) {
            ServerLevel level = server.getLevel(flight.pickup.dimension());
            return level == null ? null : new Destination(level, pickupPoint(flight.pickup.pos()), null);
        }
        if (flight.targetHive != null)
            return hive(server, flight.targetHive);
        ServerPlayer player = flight.targetPlayer == null ? null : server.getPlayerList().getPlayer(flight.targetPlayer);
        if (player == null || player.isSpectator() || player.isRemoved())
            return null;
        ServerLevel level = player.level();
        FlightTimes.Trip trip = FlightTimes.plan(flight.fromDimension, flight.from, level.dimension(), player.position())
            .toPlayer();
        if (!trip.flyableWith(flight.upgrades))
            return null;
        return new Destination(level, FlightPath.hoverPoint(player), player);
    }

    private static @Nullable Destination hive(MinecraftServer server, GlobalPos pos) {
        ServerLevel level = server.getLevel(pos.dimension());
        if (level == null)
            return null;
        Vec3 top = Vec3.atBottomCenterOf(pos.pos()).add(0, 1.1, 0);
        if (level.isLoaded(pos.pos()) && level.getBlockEntity(pos.pos()) instanceof ApiaryBlockEntity hive)
            top = hive.launchPoint();
        return new Destination(level, top, null);
    }

    /** The way the bee flies this leg, flat: towards its destination, or a fixed way per bee between dimensions. */
    private Vec3 heading(MinecraftServer server, BeeFlight flight) {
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

    private void takeoff(MinecraftServer server, BeeFlight flight, Leg leg) {
        ServerLevel level = server.getLevel(flight.fromDimension);
        if (level != null)
            show(level, flight, leg.takeoff);
    }

    private void landing(MinecraftServer server, BeeFlight flight, Leg leg, long now) {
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
     * How a bee's shape differs from the next one's, always the same for it: 0.85 to 1.15 times as high and as far
     * out of sight, the swoop narrower the higher it flies. Bees sent together don't fly one line.
     */
    static double vary(BeeFlight flight) {
        return 0.85 + 0.3 * ((flight.id.getLeastSignificantBits() >>> 20) & 0xFFFF) / 0xFFFF;
    }

    /** Which way a bee curves: its own, always the same. */
    private static int side(BeeFlight flight) {
        return (flight.id.getMostSignificantBits() & 1) == 0 ? 1 : -1;
    }

    /** What takeoff and landing of a leg share: another dimension, the wings it needs, the coats it wears. */
    private static int sharedFlags(BeeFlight flight, @Nullable Destination destination) {
        ResourceKey<Level> to = destination == null ? flight.fromDimension : destination.level.dimension();
        int flags = FlightPath.coats(flight.fromDimension, to);
        if (to != flight.fromDimension)
            flags |= FlightPath.OTHER_WORLD;
        int needs = FlightTimes.plan(flight.fromDimension, flight.from, to,
            destination == null ? flight.from : destination.pos).needs();
        if (HiveUpgrade.BLAZE_FRAME.in(needs))
            flags |= FlightPath.FIRE;
        if (HiveUpgrade.CHORUS_FRAME.in(needs))
            flags |= FlightPath.GRAVITY;
        return flags;
    }

    private void show(ServerLevel level, BeeFlight flight, FlightPath path) {
        Vec3 pos = path.at(level, path.progress(level.getGameTime(), 0));
        if (!level.isPositionEntityTicking(BlockPos.containing(pos))) {
            hide(level.getServer(), flight);
            return;
        }
        CourierBee bee = null;
        if (flight.visual != null && level.dimension() == flight.visualDimension
            && level.getEntity(flight.visual) instanceof CourierBee existing && !existing.isRemoved())
            bee = existing;
        if (bee == null) {
            hide(level.getServer(), flight);
            bee = StickyEntityTypes.COURIER_BEE.create(level, EntitySpawnReason.EVENT);
            if (bee == null)
                return;
            bee.setCargo(flight.cargo);
            bee.snapTo(pos.x, pos.y, pos.z, 0, 0);
            level.addFreshEntity(bee);
            flight.visual = bee.getUUID();
            flight.visualDimension = level.dimension();
        }
        bee.fly(path, level.getGameTime());
    }

    private void hide(MinecraftServer server, BeeFlight flight) {
        if (flight.visual == null)
            return;
        ServerLevel level = flight.visualDimension == null ? null : server.getLevel(flight.visualDimension);
        if (level != null && level.getEntity(flight.visual) instanceof CourierBee bee)
            bee.discard();
        flight.visual = null;
        flight.visualDimension = null;
    }

    // ---- arriving ----

    private void arrive(MinecraftServer server, BeeFlight flight, long now) {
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
        // turn around: the same bee flies off from right where it dropped the stack (on top of a hive, or in front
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

    /** The bee is at the player: it hovers in front of them until they take the stack, or it gives it to them. */
    private void startWaiting(MinecraftServer server, BeeFlight flight, Destination destination, long now) {
        flight.waitUntil = now + StickyConfig.PLAYER_WAIT_TICKS;
        flight.fromDimension = destination.level.dimension();
        flight.from = destination.pos;
        destination.player.sendOverlayMessage(Component.translatable("create_sticky.flight.waiting",
            flight.cargo.getCount(), flight.cargo.getHoverName()));
        setDirty();
        waiting(server, flight, now);
    }

    /**
     * A bee waiting for the player: it follows them around; after them through a portal if it can fly there, home with
     * the stack if they left for where it can't or left the game; and it gives them the stack once it has waited long
     * enough.
     */
    private void waiting(MinecraftServer server, BeeFlight flight, long now) {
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
        long start = destination.level.getGameTime() - (now - (flight.waitUntil - StickyConfig.PLAYER_WAIT_TICKS));
        ResourceKey<Level> here = destination.level.dimension();
        show(destination.level, flight, FlightPath.waiting(flight.from, start, StickyConfig.PLAYER_WAIT_TICKS,
            FlightPath.coats(here, here), flight.waitSlot, destination.player.getId()));
    }

    /** The first place in front of the player no other bee flying to or waiting for them has. */
    private int freeSlot(BeeFlight flight) {
        int slot = 0;
        boolean taken = true;
        while (taken) {
            taken = false;
            for (BeeFlight other : flights.values())
                if (other != flight && !other.returning && other.waitSlot == slot
                    && Objects.equals(other.targetPlayer, flight.targetPlayer)) {
                    taken = true;
                    slot++;
                    break;
                }
        }
        return slot;
    }

    /** Where the waiting bee is now: the bee seen, or where it arrived. */
    private Vec3 waitingAt(MinecraftServer server, BeeFlight flight) {
        ServerLevel level = flight.visualDimension == null ? null : server.getLevel(flight.visualDimension);
        if (level != null && flight.visual != null && level.getEntity(flight.visual) instanceof CourierBee bee)
            return bee.position();
        return flight.from;
    }

    /** The player gets the stack (in their inventory, or at their feet if it is full) and the bee flies home. */
    private void handOver(MinecraftServer server, BeeFlight flight, Destination destination, long now) {
        Vec3 here = waitingAt(server, flight);
        flight.waitUntil = 0;
        flight.waitSlot = -1;
        deliver(flight, destination);
        showCargo(destination.level, flight);
        flyHome(server, flight, destination.level.dimension(), here, now);
    }

    /**
     * {@code player} takes the stack from {@code bee} with an empty hand; sneaking, from every bee waiting for them.
     * Whether a bee was waiting for them.
     */
    public boolean collect(ServerPlayer player, CourierBee bee) {
        MinecraftServer server = player.level().getServer();
        long now = now(server);
        boolean any = false;
        for (BeeFlight flight : List.copyOf(flights.values())) {
            if (!flight.waiting() || !player.getUUID().equals(flight.targetPlayer)
                || !player.isShiftKeyDown() && !bee.getUUID().equals(flight.visual))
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
     * At a packager away from any hive: takes one stack of the package waiting there (the rest waits for the next
     * bee) and flies it straight on. If its hive can't send it there, the bee takes it home and the hive sends it on.
     */
    private void pickUp(MinecraftServer server, BeeFlight flight, long now) {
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
        flight.cargo = ApiaryBlockEntity.takeStack(box);
        if (box.isEmpty())
            packager.inventory.extract(PackageItem::isPackage);
        else {
            packager.heldBox = box;
            packager.notifyUpdate();
        }
        level.playSound(null, at.pos(), SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.8f, 1.2f);
        showCargo(level, flight);
        BeeRoutes.Route route = BeeRoutes.resolve(server, at, flight.upgrades, flight.address);
        FlightTimes.Trip on = route == null ? null : route.trip(at.dimension(), top);
        if (on == null || !on.flyableWith(flight.upgrades)) {
            flyHome(server, flight, at.dimension(), top, now);
            return;
        }
        flight.targetHive = route.hive();
        flight.targetPlayer = route.player();
        flight.fromDimension = at.dimension();
        flight.from = top;
        flight.heading = null;
        flight.leg = null;
        flight.start = now;
        flight.end = now + on.ticks();
        setDirty();
    }

    private void showCargo(ServerLevel level, BeeFlight flight) {
        if (flight.visual != null && level.getEntity(flight.visual) instanceof CourierBee bee)
            bee.setCargo(flight.cargo);
    }

    /** Tells the player a bee could not follow them (they went where it can't fly, or out of the game). */
    private static void turnedBack(MinecraftServer server, BeeFlight flight) {
        ServerPlayer player = flight.targetPlayer == null ? null : server.getPlayerList().getPlayer(flight.targetPlayer);
        if (player != null && !flight.cargo.isEmpty())
            player.sendSystemMessage(Component.translatable("create_sticky.flight.turned_back")
                .withStyle(ChatFormatting.GOLD));
    }

    private void flyHome(MinecraftServer server, BeeFlight flight, ResourceKey<Level> here, Vec3 herePos, long now) {
        Destination home = hive(server, flight.home);
        Vec3 homePos = home == null ? Vec3.atCenterOf(flight.home.pos()) : home.pos;
        FlightTimes.Trip back = FlightTimes.plan(here, herePos, flight.home.dimension(), homePos);
        flight.returning = true;
        flight.fromDimension = here;
        flight.from = herePos;
        flight.heading = null;
        flight.leg = null;
        flight.start = now;
        flight.end = now + back.ticks();
        setDirty();
    }

    /** Hands the cargo over: what doesn't fit stays with the bee, which takes it back home. */
    private void deliver(BeeFlight flight, Destination destination) {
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
        GlobalPos target = flight.targetHive;
        ServerLevel level = destination.level;
        level.getChunk(target.pos());
        if (!(level.getBlockEntity(target.pos()) instanceof ApiaryBlockEntity hive)) {
            HiveDirectory.get(level.getServer()).remove(target);
            return;
        }
        int before = flight.cargo.getCount();
        flight.cargo = hive.receive(flight.cargo);
        if (flight.cargo.getCount() < before)
            level.playSound(null, target.pos(), SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 1, 1.2f);
    }

    /**
     * The bee is back: into its hive with whatever it couldn't deliver, which the hive sends again. With the hive gone
     * (or every bee slot taken), the bee and its cargo drop where the hive was.
     */
    private static void landHome(MinecraftServer server, BeeFlight flight) {
        ServerLevel level = server.getLevel(flight.home.dimension());
        if (level == null)
            level = server.overworld();
        BlockPos pos = flight.home.pos();
        level.getChunk(pos);
        ApiaryBlockEntity hive = level.getBlockEntity(pos) instanceof ApiaryBlockEntity found ? found : null;
        if (hive != null && hive.landBee())
            level.playSound(null, pos, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1, 1);
        else
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                new ItemStack(StickyItems.MECHANICAL_BEE));
        if (flight.cargo.isEmpty())
            return;
        if (hive != null)
            hive.takeBack(flight.cargo, flight.address);
        else
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, flight.cargo);
    }
}
