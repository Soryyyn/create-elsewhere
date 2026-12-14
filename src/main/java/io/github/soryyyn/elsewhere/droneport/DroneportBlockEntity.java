package io.github.soryyyn.elsewhere.droneport;

import io.github.soryyyn.elsewhere.gel.GelCubes;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.catnip.animation.LerpedFloat;
import com.zurrtum.create.catnip.animation.LerpedFloat.Chaser;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.flight.DroneRoutes;
import io.github.soryyyn.elsewhere.flight.FlightPath;
import io.github.soryyyn.elsewhere.flight.FlightTimes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Droneport: home to up to {@link DroneportInventory#DRONE_SLOTS} Wax Drones, with a wax tank and slots for its
 * modules, the packages waiting for a drone and what drones brought in ({@link DroneportInventory}).
 *
 * <p>Drones go in and out through the hatch on top. A pad on a spring lifts a drone out of the wax and the spring pops
 * it up; drones coming home drop in onto the pad, which sinks back into the wax; drones from other ports hover over the
 * hatch and drop their stack in. The server tells the clients when ({@link #signal}); the renderer and the sounds run on
 * those times. A block on the hatch closes the port: it sends nothing and takes nothing in, though its own drones still
 * melt in through the block.
 *
 * <p>It opens the packages it gets (from a packager next to it, a funnel, or by hand) and sends one drone per stack in
 * them, to the port or player on the address. Drones also fly to packagers on its network that have no port next to
 * them and take one stack of the package there at a time. What drones bring in lands in the arrived slots, for funnels
 * or hoppers to take out; what doesn't fit goes back home with the drone and is sent again later.
 */
public class DroneportBlockEntity extends SmartBlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int WAX_MB = 4000;
    /** Block events: a drone leaves; the hatch opens for a drone coming home, or for one dropping a stack in (the
     * param: ticks until it gets there); a drone came home; a stack was dropped in (which one comes with the port's
     * data: a block event's param is only a byte). */
    public static final int EVENT_LAUNCH = 1, EVENT_OPEN_HOME = 2, EVENT_OPEN_DROP = 3, EVENT_LANDED = 4,
        EVENT_DROPPED = 5;
    /** How long the hatch takes to open or shut, and how long it stays open after a drone left, in ticks. */
    public static final int HATCH_TICKS = 4, LAUNCH_OPEN_TICKS = 16;
    /** How long a stack dropped in takes to fall into the wax, in ticks. */
    public static final int DROP_TICKS = 8;
    /** How long a port waits before sending again after a drone brought something back undelivered. */
    private static final int RETRY_TICKS = 200;
    private static final int MAX_ADDRESS = 64;

    public final DroneportInventory inventory = new DroneportInventory(this::inventoryChanged);
    private final WaxTank wax = new WaxTank(WAX_MB * WaxTank.MB, this::onWaxChanged);
    /** Client side: the wax level shown, gliding to the real one like the fluid in Create's tanks. */
    private @Nullable LerpedFloat waxLevel;
    private String address = "";
    private boolean acceptsPackages = true;
    /** When each drone home from a trip is rested. Not saved: a rest is short. */
    private final List<Long> resting = new ArrayList<>();
    private long retryAt;
    /** Whether a block sat on the hatch at the last check: synced, for goggles and the screen. */
    private boolean hatchBlocked;
    /** Drones of this port out flying: counted on the server, synced for goggles and the screen. */
    private int dronesOut;
    private boolean syncPending;

    // client only: when things happened at the hatch (game times), for the renderer and the sounds
    private long hatchOpenAt = Long.MIN_VALUE / 2, hatchShutAt = Long.MIN_VALUE / 2;
    private long launchedAt = Long.MIN_VALUE / 2, homeOpenAt = Long.MIN_VALUE / 2, landedAt = Long.MIN_VALUE / 2;
    private long droppedAt = Long.MIN_VALUE / 2;
    /** The last stack dropped in through the hatch: set on the server ({@link #dropIn}), sent in the client data. */
    private ItemStack dropped = ItemStack.EMPTY;

    /** What the screen shows besides the slots: wax, its capacity, drones out flying, and a blocked hatch. */
    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> wax.millibuckets();
                case 1 -> wax.capacityMillibuckets();
                case 2 -> dronesOut;
                case 3 -> hatchBlocked() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public DroneportBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.DRONEPORT, pos, state);
        setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    // ---- ticking ----

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide()) {
            float fill = waxFill();
            if (waxLevel == null)
                waxLevel = LerpedFloat.linear().startWithValue(fill);
            waxLevel.chase(fill, 0.5f, Chaser.EXP);
            waxLevel.tickChaser();
            hatchSounds();
        }
        if (syncPending && level != null && !level.isClientSide() && level.getGameTime() % 10 == 0) {
            syncPending = false;
            sendData();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!(level instanceof ServerLevel server))
            return;
        // redstone power closes the port to what drones bring
        boolean powered = server.hasNeighborSignal(worldPosition);
        if (acceptsPackages == powered) {
            acceptsPackages = !powered;
            notifyUpdate();
        }
        int out = DroneFlights.get(server.getServer()).from(globalPos()).size();
        if (out != dronesOut) {
            dronesOut = out;
            sendData();
        }
        boolean blocked = hatchBlocked();
        if (blocked != hatchBlocked) {
            hatchBlocked = blocked;
            sendData();
        }
        openOwnPackages();
        drainWaxCubes();
        pullFromPackagers(server);
        // one drone leaves each time (every half second): drones sent together don't fly as one; none through a
        // blocked hatch
        if (!blocked && server.getGameTime() >= retryAt && !dispatch(server))
            fetchFromNetwork(server);
        updateDirectory();
    }

    /** Records this port in the directory now (on the server). */
    public void updateDirectory() {
        if (level instanceof ServerLevel server)
            PortDirectory.get(server.getServer()).update(this);
    }

    // ---- what it is ----

    public GlobalPos globalPos() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public String ownAddress() {
        return address;
    }

    /** Whether it takes in what drones bring: not while powered or with its hatch blocked. */
    public boolean acceptsPackages() {
        return acceptsPackages && !hatchBlocked();
    }

    /** Whether redstone power closes it. */
    public boolean powered() {
        return !acceptsPackages;
    }

    /** Whether a block sits on the hatch: one drones can't get past (anything with a collision shape). */
    public boolean hatchBlocked() {
        if (level == null)
            return false;
        if (level.isClientSide())
            return hatchBlocked;
        BlockPos above = worldPosition.above();
        return !level.getBlockState(above).getCollisionShape(level, above).isEmpty();
    }

    /** Names the port (its address, for what is sent port to port). */
    public void setAddress(@Nullable String address) {
        String trimmed = address == null ? "" : address.trim();
        this.address = trimmed.length() > MAX_ADDRESS ? trimmed.substring(0, MAX_ADDRESS) : trimmed;
        notifyUpdate();
        updateDirectory();
    }

    public WaxTank wax() {
        return wax;
    }

    public int modules() {
        return inventory.modules();
    }

    public boolean has(PortModule module) {
        return module.in(modules());
    }

    /** Where drones leave and land: just above the middle of the hatch, where their feet are on the raised pad. */
    public Vec3 launchPoint() {
        return Vec3.atLowerCornerOf(worldPosition).add(0.5, 1.1, 0.5);
    }

    /**
     * The logistics network of a packager next to the port: the one of the stock link on it. Null without one. Its
     * orders are what the port's drones fly.
     */
    public @Nullable UUID network() {
        if (level == null)
            return null;
        for (Direction side : Direction.values())
            if (level.getBlockEntity(worldPosition.relative(side)) instanceof PackagerBlockEntity packager)
                for (Direction linkSide : Direction.values())
                    if (level.getBlockEntity(packager.getBlockPos().relative(linkSide))
                        instanceof PackagerLinkBlockEntity link && link.getPackager() == packager
                        && link.behaviour != null && link.behaviour.freqId != null)
                        return link.behaviour.freqId;
        return null;
    }

    // ---- drones ----

    /** Wax Drones at home. */
    public int drones() {
        return inventory.drones();
    }

    public int dronesOut() {
        return dronesOut;
    }

    /** Drones home and rested, ready to fly. */
    public int readyDrones() {
        long now = level == null ? 0 : level.getGameTime();
        resting.removeIf(until -> until <= now);
        return Math.max(0, drones() - resting.size());
    }

    /** Whether one more drone fits: home and out together make at most {@link DroneportInventory#DRONE_SLOTS}. */
    public boolean roomForDrone() {
        int out = level instanceof ServerLevel server ? DroneFlights.get(server.getServer()).from(globalPos()).size()
            : dronesOut;
        return drones() + out < DroneportInventory.DRONE_SLOTS;
    }

    /** A drone is back from a trip: into its slot, to rest a while. False if every slot is taken. */
    public boolean landDrone() {
        if (!inventory.putDrone())
            return false;
        if (level != null)
            resting.add(level.getGameTime() + ElsewhereConfig.REST_TICKS);
        return true;
    }

    // ---- what comes in ----

    /** Takes what a drone brought; returns what didn't fit (everything while the port is powered or blocked). */
    public ItemStack receive(ItemStack stack) {
        if (!acceptsPackages())
            return stack;
        return inventory.arrive(stack);
    }

    // ---- the hatch ----

    /**
     * Tells the clients what happens at the hatch (an {@code EVENT_} and its param, 0 to 255), on the server. Only
     * while blocks tick here: the game keeps a block event for later otherwise, and it would play out stale.
     */
    public void signal(int event, int param) {
        if (level != null && !level.isClientSide() && level.shouldTickBlocksAt(worldPosition))
            level.blockEvent(worldPosition, getBlockState().getBlock(), event, Mth.clamp(param, 0, 255));
    }

    /** A stack was dropped in through the hatch: the clients see it fall (on the server). */
    public void dropIn(ItemStack stack) {
        dropped = stack.copyWithCount(1);
        sendData();
        signal(EVENT_DROPPED, 0);
    }

    @Override
    public boolean triggerEvent(int event, int param) {
        if (level == null || event < EVENT_LAUNCH || event > EVENT_DROPPED)
            return super.triggerEvent(event, param);
        if (!level.isClientSide())
            return true;
        long now = level.getGameTime();
        switch (event) {
            case EVENT_LAUNCH -> {
                launchedAt = now;
                openHatch(now, LAUNCH_OPEN_TICKS);
            }
            case EVENT_OPEN_HOME -> {
                homeOpenAt = now;
                openHatch(now, param + 10);
            }
            case EVENT_OPEN_DROP -> openHatch(now, param + 10);
            case EVENT_LANDED -> {
                landedAt = now;
                hatchShutAt = Math.max(hatchShutAt, now + 10);
            }
            case EVENT_DROPPED -> {
                droppedAt = now;
                hatchShutAt = Math.max(hatchShutAt, now + DROP_TICKS + 2);
            }
            default -> {
            }
        }
        return true;
    }

    /** Opens the hatch now (unless it is open already) and keeps it open {@code ticks} at least. */
    private void openHatch(long now, int ticks) {
        if (now >= hatchShutAt)
            hatchOpenAt = now;
        hatchShutAt = Math.max(hatchShutAt, now + ticks);
    }

    /** Ticks from {@code at} to the game time {@code now} plus {@code partialTick} (counted in long: a float can't
     * hold a game time to the tick in an old world). */
    private static float since(long at, long now, float partialTick) {
        return (float) (now - at) + partialTick;
    }

    /** How open the hatch is at the game time {@code now} plus {@code partialTick}, 0 shut to 1 open; client side. */
    public float hatchOpen(long now, float partialTick) {
        float opening = Mth.clamp(since(hatchOpenAt, now, partialTick) / HATCH_TICKS, 0, 1);
        float shutting = Mth.clamp(since(hatchShutAt, now, partialTick) / HATCH_TICKS, 0, 1);
        return opening * (1 - shutting);
    }

    /**
     * Where the pad is at the game time {@code now} plus {@code partialTick}, 0 down in the wax to 1 up in the hatch, and
     * whether a drone sits on it; client
     * side. It lifts a drone out to launch, sinks empty and the next one at home shows on it; it rises empty for a drone
     * coming home and sinks with it.
     */
    public Pad pad(long now, float partialTick) {
        boolean home = drones() > 0;
        float sinceLaunch = since(launchedAt, now, partialTick), sinceOpen = since(homeOpenAt, now, partialTick),
            sinceLanded = since(landedAt, now, partialTick);
        float latest = Math.min(sinceLaunch, Math.min(sinceOpen, sinceLanded));
        if (latest == sinceLaunch && sinceLaunch < 20) {
            int lift = FlightPath.LAUNCH_HIDDEN;
            if (sinceLaunch < lift)
                return new Pad(ease((sinceLaunch - 2) / (lift - 2)), true);
            if (sinceLaunch < lift + 2)
                return new Pad(1, false);
            return new Pad(1 - ease((sinceLaunch - lift - 2) / (18 - lift)), false);
        }
        if (latest == sinceOpen && sinceOpen < 80)
            return new Pad(ease(sinceOpen / 8) * (1 - ease((sinceOpen - 70) / 8)), false);
        if (latest == sinceLanded && sinceLanded < 10)
            return new Pad(1 - ease((sinceLanded - 2) / 8), true);
        return new Pad(0, home);
    }

    /** @param height 0 down in the wax to 1 up in the hatch */
    public record Pad(float height, boolean drone) {
    }

    /** The stack dropped in through the hatch, and how far it has fallen at the game time {@code now} plus
     * {@code partialTick} (0 to 1), or null. */
    public @Nullable Dropping dropping(long now, float partialTick) {
        float fallen = since(droppedAt, now, partialTick) / DROP_TICKS;
        return dropped.isEmpty() || fallen < 0 || fallen >= 1 ? null : new Dropping(dropped, fallen);
    }

    public record Dropping(ItemStack stack, float fallen) {
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /**
     * The hatch's sounds, on the client, at the times the server sent: flaps clanking open and shut, the clockwork wound as
     * the pad lifts a drone, the spring's boing, a drone settling on the pad, a stack plopping into the wax.
     */
    private void hatchSounds() {
        long now = level.getGameTime();
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 1, z = worldPosition.getZ() + 0.5;
        if (now == hatchOpenAt)
            level.playLocalSound(x, y, z, SoundEvents.COPPER_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.7f, 1.2f, false);
        if (now == hatchShutAt)
            level.playLocalSound(x, y, z, SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 1.2f, false);
        long launch = now - launchedAt;
        if (launch == 3 || launch == 5 || launch == 7)
            level.playLocalSound(x, y - 0.4, z, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.4f,
                1.6f + launch * 0.05f, false);
        if (launch == FlightPath.LAUNCH_HIDDEN) {
            level.playLocalSound(x, y, z, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.3f, 1.8f, false);
            level.playLocalSound(x, y, z, SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.9f, 1.6f, false);
        }
        if (now == landedAt)
            level.playLocalSound(x, y, z, SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.6f, 1.3f, false);
        if (now == landedAt + 6 || now == droppedAt + DROP_TICKS - 1)
            level.playLocalSound(x, y - 0.5, z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.8f, 0.7f,
                false);
        if (now == droppedAt)
            level.playLocalSound(x, y + 0.9, z, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, 1.7f, false);
    }

    /**
     * A drone brought {@code cargo} back undelivered: it waits in a package addressed as before, and the port holds off
     * sending for a while.
     */
    public void takeBack(ItemStack cargo, String address) {
        retryAt = level.getGameTime() + RETRY_TICKS;
        ItemStack box = PackageItem.containing(List.of(cargo));
        if (!address.isBlank())
            PackageItem.addAddress(box, address);
        if (!inventory.wait(box))
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
                worldPosition.getZ() + 0.5, box);
    }

    private boolean addressedHere(ItemStack box) {
        return !address.isEmpty() && PackageItem.matchAddress(box, address);
    }

    /** Packages addressed to this port itself are opened into the arrived slots, as far as they fit. */
    private void openOwnPackages() {
        for (int slot = DroneportInventory.WAITING; slot < DroneportInventory.WAITING + DroneportInventory.WAITING_SLOTS; slot++) {
            ItemStack box = inventory.getItem(slot);
            if (!PackageItem.isPackage(box) || !addressedHere(box))
                continue;
            List<ItemStack> left = new ArrayList<>();
            for (ItemStack stack : contents(box)) {
                ItemStack rest = inventory.arrive(stack);
                if (!rest.isEmpty())
                    left.add(rest);
            }
            if (left.isEmpty())
                inventory.setItem(slot, ItemStack.EMPTY);
            else {
                ItemStack rest = box.copy();
                rest.set(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.fromItems(left));
                inventory.setItem(slot, rest);
            }
        }
    }

    /**
     * Molten Wax Gel Cubes in the arrived slots (a drone brought them): a bucket into the tank each time, while it has
     * room. The copper sheets of an emptied cube stay in its slot.
     */
    private void drainWaxCubes() {
        if (wax.capacityMillibuckets() - wax.millibuckets() < 1000)
            return;
        for (int slot = DroneportInventory.ARRIVED; slot < DroneportInventory.ARRIVED + DroneportInventory.ARRIVED_SLOTS; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!GelCubes.holds(stack, ElsewhereFluids.MOLTEN_WAX))
                continue;
            wax.fill(1000);
            inventory.setItem(slot, GelCubes.takeBucket(stack));
            return;
        }
    }

    /** Packages waiting for a drone (not the ones addressed here). */
    public int packagesWaiting() {
        int count = 0;
        for (int slot = DroneportInventory.WAITING; slot < DroneportInventory.WAITING + DroneportInventory.WAITING_SLOTS; slot++) {
            ItemStack box = inventory.getItem(slot);
            if (PackageItem.isPackage(box) && !addressedHere(box))
                count++;
        }
        return count;
    }

    // ---- sending ----

    /** Whether this port's drones can take {@code box} where it is addressed, from here. */
    private boolean sendable(ServerLevel level, ItemStack box) {
        DroneRoutes.Route route = DroneRoutes.resolve(level, this, PackageItem.getAddress(box));
        return route != null && route.trip(level.dimension(), launchPoint()).flyableWith(modules());
    }

    /** Takes packages from packagers next to the port that its drones can take where they're addressed. */
    private void pullFromPackagers(ServerLevel level) {
        if (!inventory.hasWaitingRoom())
            return;
        for (Direction side : Direction.values()) {
            if (!(level.getBlockEntity(worldPosition.relative(side)) instanceof PackagerBlockEntity packager))
                continue;
            while (inventory.hasWaitingRoom()) {
                ItemStack box = packager.inventory.extract(stack -> PackageItem.isPackage(stack)
                    && !addressedHere(stack) && sendable(level, stack));
                if (box.isEmpty())
                    break;
                inventory.wait(box);
            }
        }
    }

    /** Sends a drone with one stack of the first waiting package it can, if a drone and the wax are there. */
    private boolean dispatch(ServerLevel level) {
        Vec3 launch = launchPoint();
        for (int slot = DroneportInventory.WAITING; slot < DroneportInventory.WAITING + DroneportInventory.WAITING_SLOTS; slot++) {
            if (readyDrones() == 0)
                return false;
            ItemStack box = inventory.getItem(slot);
            if (!PackageItem.isPackage(box) || addressedHere(box))
                continue;
            String to = PackageItem.getAddress(box);
            DroneRoutes.Route route = DroneRoutes.resolve(level, this, to);
            if (route == null)
                continue;
            FlightTimes.Trip trip = route.trip(level.dimension(), launch);
            int cost = trip.waxMb(1);
            if (!trip.flyableWith(modules()) || wax.millibuckets() < cost)
                continue;
            ItemStack rest = box.copy();
            ItemStack cargo = takeStack(rest);
            inventory.setItem(slot, rest.isEmpty() ? ItemStack.EMPTY : rest);
            if (cargo.isEmpty())
                continue;
            wax.drain(cost);
            inventory.takeDrone();
            DroneFlights.get(level.getServer()).launch(level, this, cargo, to, route, trip.ticks());
            // the rest of the package leaves with the next drone
            return true;
        }
        return false;
    }

    /**
     * Sends drones to packagers on the port's network that no port is next to (Create packs an order at every packager
     * holding some of it), one drone for each stack of the package waiting there.
     */
    private void fetchFromNetwork(ServerLevel level) {
        UUID network = network();
        if (network == null || readyDrones() == 0)
            return;
        DroneFlights flights = DroneFlights.get(level.getServer());
        Vec3 launch = launchPoint();
        for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network, false)) {
            if (readyDrones() == 0)
                return;
            if (!(link.blockEntity instanceof PackagerLinkBlockEntity stockLink))
                continue;
            PackagerBlockEntity packager = stockLink.getPackager();
            if (packager == null || !(packager.getLevel() instanceof ServerLevel there)
                || !PackageItem.isPackage(packager.heldBox) || nextToPort(there, packager.getBlockPos()))
                continue;
            GlobalPos at = GlobalPos.of(there.dimension(), packager.getBlockPos());
            if (flights.fetching(at) >= contents(packager.heldBox).size())
                continue;
            DroneRoutes.Route route = DroneRoutes.resolve(level.getServer(), at, modules(),
                PackageItem.getAddress(packager.heldBox));
            if (route == null)
                continue;
            Vec3 top = DroneFlights.pickupPoint(at.pos());
            FlightTimes.Trip out = FlightTimes.plan(level.dimension(), launch, at.dimension(), top);
            FlightTimes.Trip on = route.trip(at.dimension(), top);
            int cost = out.waxMb() + on.waxMb(1);
            if (!out.flyableWith(modules()) || !on.flyableWith(modules()) || wax.millibuckets() < cost)
                continue;
            wax.drain(cost);
            inventory.takeDrone();
            flights.launchFetch(level, this, at, out.ticks());
            return;
        }
    }

    private static boolean nextToPort(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values())
            if (level.getBlockEntity(pos.relative(side)) instanceof DroneportBlockEntity)
                return true;
        return false;
    }

    /** The stacks in a package. */
    public static List<ItemStack> contents(ItemStack box) {
        List<ItemStack> stacks = new ArrayList<>();
        box.getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
            .forEach(stacks::add);
        return stacks;
    }

    /** Takes the first stack out of {@code box}; an emptied box ends up empty (count 0). */
    public static ItemStack takeStack(ItemStack box) {
        List<ItemStack> stacks = contents(box);
        if (stacks.isEmpty()) {
            box.setCount(0);
            return ItemStack.EMPTY;
        }
        ItemStack first = stacks.removeFirst();
        if (stacks.isEmpty())
            box.setCount(0);
        else
            box.set(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.fromItems(stacks));
        return first;
    }

    // ---- interaction ----

    /**
     * Wax Drones and modules go into their slots, a Molten Wax bucket or Gel Cube gives the tank a bucket, a named
     * name tag names the port. Anything else opens the screen.
     */
    public InteractionResult useItem(Player player, InteractionHand hand, ItemStack held) {
        if (held.is(ElsewhereItems.WAX_DRONE)) {
            if (!roomForDrone())
                return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                inventory.putDrone();
                held.consume(1, player);
                level.playSound(null, worldPosition, SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 1.1f);
            }
            return InteractionResult.SUCCESS;
        }
        PortModule module = PortModule.of(held);
        if (module != null) {
            int slot = DroneportInventory.slotOf(module);
            if (!inventory.getItem(slot).isEmpty())
                return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                inventory.setItem(slot, held.copyWithCount(1));
                held.consume(1, player);
                level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(ElsewhereFluids.MOLTEN_WAX_BUCKET)) {
            int mb = 1000;
            if (wax.capacityMillibuckets() - wax.millibuckets() < mb)
                return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                wax.fill(mb);
                level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET)));
            }
            return InteractionResult.SUCCESS;
        }
        if (GelCubes.holds(held, ElsewhereFluids.MOLTEN_WAX)) {
            if (wax.capacityMillibuckets() - wax.millibuckets() < 1000)
                return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                wax.fill(1000);
                level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, GelCubes.takeBucket(held)));
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)) {
            if (!level.isClientSide()) {
                String name = held.getHoverName().getString();
                setAddress(name);
                level.playSound(null, worldPosition, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.6f, 1.2f);
                player.sendOverlayMessage(Component.translatable("create_elsewhere.port.named", name));
            }
            return InteractionResult.SUCCESS;
        }
        // a Buzzer links the port, a wrench wrenches it; anything else opens the screen
        if (held.getItem() instanceof io.github.soryyyn.elsewhere.buzzer.BuzzerItem || held.is(AllItems.WRENCH))
            return InteractionResult.PASS;
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // ---- screen ----

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.create_elsewhere.droneport");
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return worldPosition;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new DroneportMenu(id, playerInventory, this);
    }

    // ---- changes ----

    private boolean loading;

    private void inventoryChanged() {
        if (loading || level == null)
            return;
        setChanged();
        if (level.isClientSide())
            return;
        syncPending = true;
        // the modules show on the port
        BlockState state = getBlockState();
        BlockState shown = state;
        int mask = modules();
        for (PortModule module : PortModule.values())
            if (shown.hasProperty(module.property()))
                shown = shown.setValue(module.property(), module.in(mask));
        if (shown != state)
            level.setBlock(worldPosition, shown, 3);
    }

    /** How full of wax the port is, 0 to 1. */
    public float waxFill() {
        int capacity = wax.capacityMillibuckets();
        return capacity <= 0 ? 0 : Math.clamp(wax.millibuckets() / (float) capacity, 0, 1);
    }

    /** Client side: the wax level to draw, 0 to 1, gliding when it changes. */
    public float shownWax(float partialTick) {
        return waxLevel == null ? waxFill() : waxLevel.getValue(partialTick);
    }

    private void onWaxChanged() {
        setChanged();
        syncPending = true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            PortDirectory.get(server.getServer()).remove(globalPos());
            Containers.dropContents(level, pos, inventory);
        }
        super.preRemoveSideEffects(pos, state);
    }

    // ---- saving ----

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        wax.write(view.child("Wax"));
        view.putString("Address", address);
        view.putBoolean("Accepts", acceptsPackages);
        inventory.write(view);
        if (clientPacket) {
            view.putInt("DronesOut", dronesOut);
            view.putBoolean("HatchBlocked", hatchBlocked);
            if (!dropped.isEmpty())
                view.store("Dropped", ItemStack.CODEC, dropped);
        } else
            view.putLong("RetryAt", retryAt);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        view.child("Wax").ifPresent(wax::read);
        address = view.getStringOr("Address", "");
        acceptsPackages = view.getBooleanOr("Accepts", true);
        loading = true;
        inventory.read(view);
        loading = false;
        if (clientPacket) {
            dronesOut = view.getIntOr("DronesOut", 0);
            hatchBlocked = view.getBooleanOr("HatchBlocked", false);
            dropped = view.read("Dropped", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        } else
            retryAt = view.getLongOr("RetryAt", 0);
    }
}
