package io.github.soryyyn.sticky.flight;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import io.github.soryyyn.sticky.StickyConfig;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.mojang.serialization.Codec;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import io.github.soryyyn.sticky.registry.StickyAttachments;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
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
 * Every bee out of its hive, saved with the world, and the server tick that moves them along. A leg of a flight is a
 * {@link #TAKEOFF_TICKS} takeoff, a timer, and a {@link #LANDING_TICKS} landing; the bee is only spawned (as a
 * {@link CourierBee}) for takeoff and landing, and only where the chunk is loaded. Arriving at an unloaded hive loads
 * its chunk for a moment, so deliveries never wait for a player to be there.
 */
public class BeeFlights extends SavedData {
    public static final int TAKEOFF_TICKS = 20;
    public static final int LANDING_TICKS = 20;
    /** How long bees wait for their carried hive to be put down before they give up on it (10 minutes). */
    private static final int CARRIED_WAIT_TICKS = 12000;
    /** How often a bee waiting for its carried hive looks again. */
    private static final int CARRIED_RETRY_TICKS = 80;
    private static final double CLIMB = 14;
    private static final double REACH = 8;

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

    public void launch(ServerLevel level, MechanicalHiveBlockEntity hive, BeeVariant variant, ItemStack cargo,
        BeeRoutes.Route route, int ticks) {
        long now = now(level.getServer());
        boolean royal = hive.honey().royalJelly();
        BeeFlight flight = new BeeFlight(UUID.randomUUID(), variant, cargo, hive.globalPos(), route.hive(),
            route.player(), level.dimension(), hive.launchPoint(), false, now, now + (royal ? FlightTimes.royalTicks(ticks) : ticks));
        flight.royal = royal;
        flights.put(flight.id, flight);
        level.playSound(null, hive.getBlockPos(), SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 1, 1);
        setDirty();
    }

    /**
     * Sends a bee from {@code hive} to the packager at {@code packager}, away from any hive, to pick up a package for
     * {@code route} there.
     */
    public void launchFetch(ServerLevel level, MechanicalHiveBlockEntity hive, BeeVariant variant, GlobalPos packager,
        BeeRoutes.Route route, int ticks) {
        long now = now(level.getServer());
        boolean royal = hive.honey().royalJelly();
        BeeFlight flight = new BeeFlight(UUID.randomUUID(), variant, ItemStack.EMPTY, hive.globalPos(), route.hive(),
            route.player(), level.dimension(), hive.launchPoint(), false, now, now + (royal ? FlightTimes.royalTicks(ticks) : ticks));
        flight.royal = royal;
        flight.pickup = packager;
        flights.put(flight.id, flight);
        level.playSound(null, hive.getBlockPos(), SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 1, 1);
        setDirty();
    }

    /** Whether a bee is on its way to pick up at the packager at {@code packager}. */
    public boolean fetching(GlobalPos packager) {
        for (BeeFlight flight : flights.values())
            if (packager.equals(flight.pickup))
                return true;
        return false;
    }

    /** Where a bee lands to pick up at a packager: on top of it. */
    public static Vec3 pickupPoint(BlockPos packager) {
        return Vec3.atBottomCenterOf(packager).add(0, 1.1, 0);
    }

    /** The flights of bees living in the hive at {@code home}. */
    /**
     * The hive at {@code from} was carried to {@code to}: its bees out come home there, and bees on their way to it fly
     * on to its new place (the leg in the air is planned again, from where it started).
     */
    public void moved(MinecraftServer server, GlobalPos from, GlobalPos to) {
        for (BeeFlight flight : flights.values()) {
            boolean home = flight.home.equals(from);
            boolean target = from.equals(flight.targetHive);
            if (home)
                flight.home = to;
            if (target)
                flight.targetHive = to;
            if ((home && flight.returning) || (target && !flight.returning && flight.pickup == null))
                replan(server, flight);
        }
        setDirty();
    }

    private void replan(MinecraftServer server, BeeFlight flight) {
        Destination destination = destination(server, flight);
        if (destination == null)
            return;
        flight.heading = null;
        flight.end = flight.start + flight.ticks(FlightTimes.plan(flight.fromDimension, flight.from,
            destination.level.dimension(), destination.pos));
    }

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
        long sinceStart = now - flight.start;
        long untilEnd = flight.end - now;
        if (untilEnd <= 0)
            arrive(server, flight, now);
        else if (sinceStart < TAKEOFF_TICKS)
            takeoff(server, flight, (sinceStart + 1) / (float) TAKEOFF_TICKS);
        else if (untilEnd > LANDING_TICKS)
            hide(server, flight);
        else
            landing(server, flight, 1 - (untilEnd - 1) / (float) LANDING_TICKS);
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
        FlightTimes.Trip trip = FlightTimes.plan(flight.fromDimension, flight.from, level.dimension(), player.position());
        if (!trip.bees().contains(flight.variant))
            return null;
        return new Destination(level, player.position().add(0, player.getBbHeight() + 0.45, 0), player);
    }

    private static @Nullable Destination hive(MinecraftServer server, GlobalPos pos) {
        ServerLevel level = server.getLevel(pos.dimension());
        if (level == null)
            return null;
        Vec3 top = Vec3.atBottomCenterOf(pos.pos()).add(0, 1.1, 0);
        if (level.isLoaded(pos.pos()) && level.getBlockEntity(pos.pos()) instanceof MechanicalHiveBlockEntity hive)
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

    private void takeoff(MinecraftServer server, BeeFlight flight, float progress) {
        ServerLevel level = server.getLevel(flight.fromDimension);
        if (level == null)
            return;
        Vec3 pos = flight.from.add(heading(server, flight).scale(REACH * progress * progress)).add(0, CLIMB * progress, 0);
        show(level, flight, pos);
    }

    private void landing(MinecraftServer server, BeeFlight flight, float progress) {
        Destination destination = destination(server, flight);
        if (destination == null) {
            hide(server, flight);
            return;
        }
        float left = 1 - progress;
        Vec3 pos = destination.pos.subtract(heading(server, flight).scale(REACH * left * left)).add(0, CLIMB * left, 0);
        show(destination.level, flight, pos);
    }

    private void show(ServerLevel level, BeeFlight flight, Vec3 pos) {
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
            if (flight.variant != BeeVariant.COMMON)
                bee.setAttached(StickyAttachments.BEE_VARIANT, flight.variant);
            bee.setCargo(flight.cargo);
            bee.snapTo(pos.x, pos.y, pos.z, 0, 0);
            level.addFreshEntity(bee);
            flight.visual = bee.getUUID();
            flight.visualDimension = level.dimension();
        }
        bee.driveTo(pos, level.getGameTime());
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
        if (flight.returning && waitForCarriedHome(server, flight, now))
            return;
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
        if (destination == null)
            turnedBack(server, flight);
        boolean delivered = destination != null && deliver(flight, destination);
        if (delivered)
            flight.cargo = ItemStack.EMPTY;
        // turn around: from the hive the bee entered (it's out of sight) or from right where it gave the player
        // the package (the same bee flies off)
        ResourceKey<Level> here = destination == null ? flight.fromDimension : destination.level.dimension();
        Vec3 herePos = destination == null ? flight.from : destination.pos;
        if (destination == null || destination.player == null)
            hide(server, flight);
        else
            showCargo(destination.level, flight);
        flyHome(server, flight, here, herePos, now);
    }

    /**
     * Home is being carried (Carry On): the bee waits around its old spot until it's put down, for up to
     * {@link #CARRIED_WAIT_TICKS}, and then gives up as if the hive were gone.
     */
    private boolean waitForCarriedHome(MinecraftServer server, BeeFlight flight, long now) {
        Optional<Long> since = HiveDirectory.get(server).carriedSince(flight.home);
        if (since.isEmpty() || now - since.get() > CARRIED_WAIT_TICKS)
            return false;
        // hovering over the empty spot: each wait is a new leg from there, so when the hive is put down the bee flies
        // on from here
        flight.fromDimension = flight.home.dimension();
        flight.from = Vec3.atBottomCenterOf(flight.home.pos()).add(0, 1.1, 0);
        flight.heading = null;
        flight.start = now;
        flight.end = now + LANDING_TICKS + CARRIED_RETRY_TICKS;
        setDirty();
        return true;
    }

    /**
     * At a packager away from any hive: takes the package waiting there. Small enough for one bee and to a place this
     * bee may fly, it goes on straight there; else the bee takes it home and the hive sends it on (splitting it).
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
            ? packager.inventory.extract(stack -> PackageItem.isPackage(stack)
                && BeeRoutes.resolve(server, at, null, stack) != null)
            : ItemStack.EMPTY;
        if (box.isEmpty()) {
            flyHome(server, flight, at.dimension(), top, now);
            return;
        }
        level.playSound(null, at.pos(), SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.8f, 1.2f);
        flight.cargo = box;
        showCargo(level, flight);
        BeeRoutes.Route route = BeeRoutes.resolve(server, at, null, box);
        FlightTimes.Trip on = route == null ? null
            : FlightTimes.plan(at.dimension(), top, route.dimension(), route.pos());
        if (route == null || on == null || !on.bees().contains(flight.variant)
            || MechanicalHiveBlockEntity.stackCount(box) > StickyConfig.STACKS_PER_BEE) {
            flight.fetched = true;
            flyHome(server, flight, at.dimension(), top, now);
            return;
        }
        flight.targetHive = route.hive();
        flight.targetPlayer = route.player();
        flight.fromDimension = at.dimension();
        flight.from = top;
        flight.heading = null;
        flight.start = now;
        flight.end = now + flight.ticks(on);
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
            player.sendSystemMessage(Component.translatable("create_sticky.flight.turned_back",
                flight.variant.displayName()).withStyle(ChatFormatting.GOLD));
    }

    private void flyHome(MinecraftServer server, BeeFlight flight, ResourceKey<Level> here, Vec3 herePos, long now) {
        Destination home = hive(server, flight.home);
        Vec3 homePos = home == null ? Vec3.atCenterOf(flight.home.pos()) : home.pos;
        FlightTimes.Trip back = FlightTimes.plan(here, herePos, flight.home.dimension(), homePos);
        flight.returning = true;
        flight.fromDimension = here;
        flight.from = herePos;
        flight.heading = null;
        flight.start = now;
        flight.end = now + flight.ticks(back);
        setDirty();
    }

    private boolean deliver(BeeFlight flight, Destination destination) {
        if (destination.player != null) {
            ServerPlayer player = destination.player;
            ItemStack box = flight.cargo.copy();
            if (!player.getInventory().add(box) || !box.isEmpty())
                player.spawnAtLocation(player.level(), box);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f,
                1.4f);
            return true;
        }
        GlobalPos target = flight.targetHive;
        ServerLevel level = destination.level;
        level.getChunk(target.pos());
        if (!(level.getBlockEntity(target.pos()) instanceof MechanicalHiveBlockEntity part)) {
            HiveDirectory.get(level.getServer()).remove(target);
            return false;
        }
        MechanicalHiveBlockEntity hive = part.getControllerBE();
        if (hive == null || !hive.receive(flight.cargo.copy(), false))
            return false;
        level.playSound(null, target.pos(), SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1, 1);
        return true;
    }

    /** The bee is back: into its hive with whatever it couldn't deliver, or out into the world if the hive is gone. */
    private static void landHome(MinecraftServer server, BeeFlight flight) {
        ServerLevel level = server.getLevel(flight.home.dimension());
        if (level == null)
            level = server.overworld();
        BlockPos pos = flight.home.pos();
        level.getChunk(pos);
        MechanicalHiveBlockEntity hive = level.getBlockEntity(pos) instanceof MechanicalHiveBlockEntity part
            ? part.getControllerBE() : null;
        if (hive != null && hive.addBee(flight.variant)) {
            hive.rest(flight.variant);
            level.playSound(null, pos, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1, 1);
        } else
            Bees.release(level, Vec3.atCenterOf(pos).add(0, 1, 0), flight.variant);
        if (flight.cargo.isEmpty())
            return;
        if (hive != null && flight.fetched && hive.receive(flight.cargo, true))
            return;
        if (hive != null)
            hive.takeBack(flight.cargo);
        else
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, flight.cargo);
    }
}
