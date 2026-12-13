package io.github.soryyyn.sticky.droneport;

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
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.flight.DroneFlights;
import io.github.soryyyn.sticky.flight.DroneRoutes;
import io.github.soryyyn.sticky.flight.FlightTimes;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.registry.StickyItems;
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
 * <p>It opens the packages it gets (from a packager next to it, a funnel, or by hand) and sends one drone per stack in
 * them, to the port or player on the address. Drones also fly to packagers on its network that have no port next to
 * them and take one stack of the package there at a time. What drones bring in lands in the arrived slots, for funnels
 * or hoppers to take out; what doesn't fit goes back home with the drone and is sent again later.
 */
public class DroneportBlockEntity extends SmartBlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int WAX_MB = 4000;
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
    /** Drones of this port out flying: counted on the server, synced for goggles and the screen. */
    private int dronesOut;
    private boolean syncPending;

    /** What the screen shows besides the slots: wax, its capacity, and drones out flying. */
    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> wax.millibuckets();
                case 1 -> wax.capacityMillibuckets();
                case 2 -> dronesOut;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public DroneportBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.DRONEPORT, pos, state);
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
        openOwnPackages();
        pullFromPackagers(server);
        // one drone leaves each time (every half second): drones sent together don't fly as one
        if (server.getGameTime() >= retryAt && !dispatch(server))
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

    public boolean acceptsPackages() {
        return acceptsPackages;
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

    /** Where drones leave and land: just above the middle of the port's top. */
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
            resting.add(level.getGameTime() + StickyConfig.REST_TICKS);
        return true;
    }

    // ---- what comes in ----

    /** Takes what a drone brought; returns what didn't fit (everything while the port is powered). */
    public ItemStack receive(ItemStack stack) {
        if (!acceptsPackages)
            return stack;
        return inventory.arrive(stack);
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
     * Wax Drones and modules go into their slots, a Molten Wax bucket fills the tank, a named name tag names
     * the port. Anything else opens the screen.
     */
    public InteractionResult useItem(Player player, InteractionHand hand, ItemStack held) {
        if (held.is(StickyItems.WAX_DRONE)) {
            if (!roomForDrone())
                return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                inventory.putDrone();
                held.consume(1, player);
                level.playSound(null, worldPosition, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1, 1);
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
        if (held.is(StickyFluids.MOLTEN_WAX_BUCKET)) {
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
        if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)) {
            if (!level.isClientSide()) {
                String name = held.getHoverName().getString();
                setAddress(name);
                level.playSound(null, worldPosition, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.6f, 1.2f);
                player.sendOverlayMessage(Component.translatable("create_sticky.port.named", name));
            }
            return InteractionResult.SUCCESS;
        }
        // a Buzzer links the port, a wrench wrenches it; anything else opens the screen
        if (held.getItem() instanceof io.github.soryyyn.sticky.buzzer.BuzzerItem || held.is(AllItems.WRENCH))
            return InteractionResult.PASS;
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // ---- screen ----

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.create_sticky.droneport");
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
        if (clientPacket)
            view.putInt("DronesOut", dronesOut);
        else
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
        if (clientPacket)
            dronesOut = view.getIntOr("DronesOut", 0);
        else
            retryAt = view.getLongOr("RetryAt", 0);
    }
}
