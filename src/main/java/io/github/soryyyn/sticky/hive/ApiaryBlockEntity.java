package io.github.soryyyn.sticky.hive;

import io.github.soryyyn.sticky.flight.BeeFlight;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import java.util.UUID;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.api.connectivity.ConnectivityHandler;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.honey.StickyFluids;
import com.zurrtum.create.AllFluids;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.BeeRoutes;
import io.github.soryyyn.sticky.flight.FlightTimes;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * An Apiary part. Hive blocks next to each other join into one hive like Create's fluid tanks (up to 3x3
 * wide, 8 high); the controller, the bottom corner, holds the hive's packages, address and honey, while every part
 * houses up to {@link #BEES_PER_BLOCK} bees of its own, so a bigger hive sends more bees at once.
 *
 * <p>Like a frogport, the controller takes packages from packagers next to the hive and hands packages addressed to
 * it back to them to unpack. Everything else in its inventory goes out with a bee, once a bee that can make the trip
 * is home and there is honey for it.
 */
public class ApiaryBlockEntity extends PackagePortBlockEntity implements IMultiBlockEntityContainer.Fluid {
    public static final int BEES_PER_BLOCK = 3;
    public static final int HONEY_PER_BLOCK_MB = 2000;

    /** A bee home from a trip, resting until a game time. Kept on the controller, not saved: a rest is short. */
    private record Resting(BeeVariant variant, long until) {
    }

    private final List<Resting> resting = new ArrayList<>();
    private static final int MAX_WIDTH = 3;
    private static final int MAX_HEIGHT = 8;
    /** How long a hive waits before sending again after a bee brought a package back undelivered. */
    private static final int RETRY_TICKS = 200;

    protected @Nullable BlockPos controller;
    protected @Nullable BlockPos lastKnownPos;
    protected boolean updateConnectivity;
    protected int width = 1;
    protected int height = 1;
    private final HoneyTank honey;
    private final List<BeeVariant> bees = new ArrayList<>();
    private boolean syncPending;
    private long retryAt;
    /** Bees of this hive out flying (controller only; counted on the server, synced for goggles). */
    private int beesOut;
    /** Where this hive was picked up (with Carry On) until it's put down again and has told the directory. */
    private @Nullable GlobalPos carriedFrom;

    public ApiaryBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.APIARY, pos, state);
        honey = new HoneyTank(HONEY_PER_BLOCK_MB * HoneyTank.MB, this::onHoneyChanged);
    }

    // ---- ticking ----

    @Override
    public void tick() {
        super.tick();
        if (carriedFrom != null && level instanceof ServerLevel server)
            putDown(server);
        if (lastKnownPos == null)
            lastKnownPos = worldPosition;
        else if (!lastKnownPos.equals(worldPosition)) {
            removeController(true);
            lastKnownPos = worldPosition;
            return;
        }
        if (updateConnectivity)
            updateConnectivity();
        if (syncPending && level != null && !level.isClientSide() && level.getGameTime() % 10 == 0) {
            syncPending = false;
            sendData();
        }
    }

    protected void updateConnectivity() {
        updateConnectivity = false;
        if (level == null || level.isClientSide() || !isController())
            return;
        ConnectivityHandler.formMulti(this);
    }

    public void queueConnectivityUpdate() {
        updateConnectivity = true;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!(level instanceof ServerLevel server) || !isController())
            return;
        // redstone power closes the hive to packages coming in
        boolean powered = false;
        for (ApiaryBlockEntity part : parts())
            powered |= server.hasNeighborSignal(part.getBlockPos());
        if (acceptsPackages == powered) {
            acceptsPackages = !powered;
            notifyUpdate();
        }
        HiveDirectory.get(server.getServer()).update(this);
        int out = BeeFlights.get(server.getServer()).from(globalPos()).size();
        if (out != beesOut) {
            beesOut = out;
            sendData();
        }
        pushReceived(server);
        pullFromPackagers(server);
        if (server.getGameTime() >= retryAt) {
            dispatch(server);
            fetchFromNetwork(server);
        }
    }

    @Override
    protected void onOpenChange(boolean open) {
        if (level != null)
            level.playSound(null, worldPosition, open ? SoundEvents.BEEHIVE_WORK : SoundEvents.BEEHIVE_SHEAR,
                SoundSource.BLOCKS, 0.5f, 1);
    }

    @Override
    public void filterChanged() {
        super.filterChanged();
        if (level instanceof ServerLevel server && isController())
            HiveDirectory.get(server.getServer()).update(this);
    }

    // ---- carried (Carry On) ----

    /** Only a hive of one block can be picked up: carrying one block of a bigger hive would tear it apart. */
    public boolean carriable() {
        return isController() && width == 1 && height == 1;
    }

    /**
     * Picked up: called just before the hive is saved into the player's arms. The directory forgets it, so packages
     * aren't sent here, and its bees out flying wait at this spot until it's put down.
     */
    public void carriedAway() {
        if (!(level instanceof ServerLevel server))
            return;
        carriedFrom = globalPos();
        HiveDirectory.get(server.getServer()).carried(carriedFrom, BeeFlights.now(server.getServer()));
    }

    /** Put down (maybe somewhere else): bees out flying and Hive Links follow it here. */
    private void putDown(ServerLevel server) {
        GlobalPos from = carriedFrom;
        carriedFrom = null;
        GlobalPos to = globalPos();
        HiveDirectory.get(server.getServer()).moved(from, to, BeeFlights.now(server.getServer()));
        if (!from.equals(to))
            BeeFlights.get(server.getServer()).moved(server.getServer(), from, to);
        updateDirectory();
        setChanged();
    }

    /** Records this hive in the directory now (on the server, for its controller). */
    public void updateDirectory() {
        ApiaryBlockEntity hive = getControllerBE();
        if (hive != null && hive.level instanceof ServerLevel server)
            HiveDirectory.get(server.getServer()).update(hive);
    }

    /** Packages in the hive waiting for a bee (not the ones addressed here). */
    public int packagesWaiting() {
        ApiaryBlockEntity hive = controllerOrSelf();
        int count = 0;
        for (int slot = 0; slot < hive.inventory.getContainerSize(); slot++) {
            ItemStack box = hive.inventory.getItem(slot);
            if (PackageItem.isPackage(box) && !hive.addressedHere(box))
                count++;
        }
        return count;
    }

    public boolean acceptsPackages() {
        return acceptsPackages;
    }

    /** Names the hive (its address, for packages sent hive to hive). */
    public void setAddress(String address) {
        ApiaryBlockEntity hive = controllerOrSelf();
        hive.addressFilter = address == null ? "" : address.trim();
        hive.filterChanged();
        hive.notifyUpdate();
    }

    /**
     * The logistics network of a packager next to the hive: the one of the stock link on it. Null without one. Its
     * orders come out of that packager and are what the hive's bees fly.
     */
    public @Nullable UUID network() {
        if (level == null)
            return null;
        for (ApiaryBlockEntity part : parts())
            for (Direction side : Direction.values())
                if (level.getBlockEntity(part.getBlockPos().relative(side)) instanceof PackagerBlockEntity packager)
                    for (Direction linkSide : Direction.values())
                        if (level.getBlockEntity(packager.getBlockPos().relative(linkSide))
                            instanceof PackagerLinkBlockEntity link && link.getPackager() == packager
                            && link.behaviour != null && link.behaviour.freqId != null)
                            return link.behaviour.freqId;
        return null;
    }

    public GlobalPos globalPos() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public String ownAddress() {
        return addressFilter == null ? "" : addressFilter.trim();
    }

    // ---- packages ----

    private boolean addressedHere(ItemStack box) {
        String address = ownAddress();
        return !address.isEmpty() && PackageItem.matchAddress(box, address);
    }

    /** Takes a package a bee brought in; false when the hive is full or not taking packages. */
    public boolean receive(ItemStack box, boolean force) {
        if (!force && !acceptsPackages)
            return false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, box);
                notifyUpdate();
                return true;
            }
        }
        return false;
    }

    public boolean hasRoom() {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++)
            if (inventory.getItem(slot).isEmpty())
                return true;
        return false;
    }

    /** A bee brought {@code box} back undelivered: keep it and hold off sending for a while. */
    public void takeBack(ItemStack box) {
        retryAt = level.getGameTime() + RETRY_TICKS;
        if (!receive(box, true))
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
                worldPosition.getZ() + 0.5, box);
    }

    private List<Container> neighbours(ServerLevel level, boolean packagers) {
        List<Container> found = new ArrayList<>();
        for (ApiaryBlockEntity part : parts()) {
            for (Direction side : Direction.values()) {
                BlockPos pos = part.worldPosition.relative(side);
                BlockEntity be = level.getBlockEntity(pos);
                if (be == null || be instanceof ApiaryBlockEntity || be instanceof PackagerBlockEntity != packagers)
                    continue;
                Container container = be instanceof PackagerBlockEntity packager ? packager.inventory
                    : ItemHelper.getInventory(level, pos, be.getBlockState(), be, side.getOpposite());
                if (container != null && !found.contains(container))
                    found.add(container);
            }
        }
        return found;
    }

    /** Hands packages addressed to this hive to the packagers next to it (which unpack them), then other inventories. */
    private void pushReceived(ServerLevel level) {
        List<Container> targets = null;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack box = inventory.getItem(slot);
            if (box.isEmpty() || !addressedHere(box))
                continue;
            if (targets == null) {
                targets = new ArrayList<>(neighbours(level, true));
                targets.addAll(neighbours(level, false));
            }
            for (Container target : targets) {
                if (target.insert(box.copy()) == box.getCount()) {
                    inventory.setItem(slot, ItemStack.EMPTY);
                    notifyUpdate();
                    break;
                }
            }
        }
    }

    /** Takes packages from neighbouring packagers that a bee can deliver from here. */
    private void pullFromPackagers(ServerLevel level) {
        if (!hasRoom())
            return;
        for (Container packager : neighbours(level, true)) {
            while (hasRoom()) {
                ItemStack box = packager.extract(stack -> PackageItem.isPackage(stack) && !addressedHere(stack)
                    && BeeRoutes.resolve(level, this, stack) != null);
                if (box.isEmpty())
                    break;
                receive(box, true);
            }
        }
    }

    /**
     * Sends bees to pick up packages for bees waiting at packagers on the hive's network that no hive is next to
     * (Create packs an order at every packager holding some of it). One bee per packager at a time.
     */
    private void fetchFromNetwork(ServerLevel level) {
        UUID network = network();
        if (network == null || readyBees(null) == 0)
            return;
        BeeFlights flights = BeeFlights.get(level.getServer());
        Vec3 launch = launchPoint();
        for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network, false)) {
            if (!(link.blockEntity instanceof PackagerLinkBlockEntity stockLink))
                continue;
            PackagerBlockEntity packager = stockLink.getPackager();
            if (packager == null || !(packager.getLevel() instanceof ServerLevel there)
                || !PackageItem.isPackage(packager.heldBox) || nextToHive(there, packager.getBlockPos()))
                continue;
            GlobalPos at = GlobalPos.of(there.dimension(), packager.getBlockPos());
            if (flights.fetching(at))
                continue;
            BeeRoutes.Route route = BeeRoutes.resolve(level.getServer(), at, this, packager.heldBox);
            if (route == null)
                continue;
            Vec3 top = BeeFlights.pickupPoint(at.pos());
            FlightTimes.Trip out = FlightTimes.plan(level.getServer(), level.dimension(), launch, at.dimension(), top);
            FlightTimes.Trip on = FlightTimes.plan(level.getServer(), at.dimension(), top, route.dimension(),
                route.pos());
            BeeVariant bee = on.bees().stream().filter(out.bees()::contains).filter(variant -> readyBees(variant) > 0)
                .findFirst().orElse(null);
            int honey = out.honeyMb() + on.honeyMb(Math.min(stackCount(packager.heldBox), StickyConfig.STACKS_PER_BEE));
            if (bee == null || honey().millibuckets() < honey)
                continue;
            honey().drain(honey);
            takeBee(bee);
            flights.launchFetch(level, this, bee, at, route, out.ticks());
            notifyUpdate();
        }
    }

    private static boolean nextToHive(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values())
            if (level.getBlockEntity(pos.relative(side)) instanceof ApiaryBlockEntity)
                return true;
        return false;
    }

    /** Whether a bee of this hive (at home or out) can fly from {@code from} to {@code to}. */
    public boolean canFly(GlobalPos from, GlobalPos to) {
        ApiaryBlockEntity hive = controllerOrSelf();
        if (!(hive.level instanceof ServerLevel server))
            return false;
        FlightTimes.Trip trip = FlightTimes.plan(server.getServer(), from.dimension(), Vec3.atCenterOf(from.pos()),
            to.dimension(), Vec3.atCenterOf(to.pos()));
        List<BeeFlight> out = BeeFlights.get(server.getServer()).from(hive.globalPos());
        return trip.bees().stream().anyMatch(variant -> hive.bees(variant) > 0
            || out.stream().anyMatch(flight -> flight.variant() == variant));
    }

    /** How many stacks a package holds. */
    public static int stackCount(ItemStack box) {
        return (int) box.getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY)
            .nonEmptyItemCopyStream().count();
    }

    private void dispatch(ServerLevel level) {
        Vec3 launch = launchPoint();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack box = inventory.getItem(slot);
            if (!PackageItem.isPackage(box) || addressedHere(box))
                continue;
            BeeRoutes.Route route = BeeRoutes.resolve(level, this, box);
            if (route == null)
                continue;
            FlightTimes.Trip trip = FlightTimes.plan(level.getServer(), level.dimension(), launch, route.dimension(),
                route.pos());
            BeeVariant bee = trip.bees().stream().filter(variant -> readyBees(variant) > 0).findFirst().orElse(null);
            int honey = trip.honeyMb(Math.min(stackCount(box), StickyConfig.STACKS_PER_BEE));
            if (bee == null || honey().millibuckets() < honey)
                continue;
            ItemStack cargo = splitOff(box);
            inventory.setItem(slot, box.isEmpty() ? ItemStack.EMPTY : box);
            honey().drain(honey);
            takeBee(bee);
            BeeFlights.get(level.getServer()).launch(level, this, bee, cargo, route, trip.ticks());
            notifyUpdate();
            // the rest of a split package leaves with the next bee right away
            if (!box.isEmpty())
                slot--;
        }
    }

    /**
     * Takes what one bee carries off {@code box}: the whole package if it holds at most
     * {@link StickyConfig#STACKS_PER_BEE} stacks, else a copy of it with that many stacks, leaving the rest in
     * {@code box}.
     */
    public static ItemStack splitOff(ItemStack box) {
        ItemContainerContents contents = box.getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY);
        List<ItemStack> stacks = new ArrayList<>();
        contents.nonEmptyItemCopyStream().forEach(stacks::add);
        if (stacks.size() <= StickyConfig.STACKS_PER_BEE) {
            ItemStack whole = box.copy();
            box.setCount(0);
            return whole;
        }
        ItemStack part = box.copy();
        part.set(AllDataComponents.PACKAGE_CONTENTS,
            ItemContainerContents.fromItems(stacks.subList(0, StickyConfig.STACKS_PER_BEE)));
        box.set(AllDataComponents.PACKAGE_CONTENTS,
            ItemContainerContents.fromItems(stacks.subList(StickyConfig.STACKS_PER_BEE, stacks.size())));
        return part;
    }

    /** Where bees leave and land: the middle of the hive's top. */
    public Vec3 launchPoint() {
        ApiaryBlockEntity c = controllerOrSelf();
        return Vec3.atLowerCornerOf(c.worldPosition).add(c.width / 2.0, c.height + 0.1, c.width / 2.0);
    }

    // ---- bees ----

    public List<ApiaryBlockEntity> parts() {
        ApiaryBlockEntity c = getControllerBE();
        if (c == null || level == null)
            return List.of(this);
        List<ApiaryBlockEntity> parts = new ArrayList<>();
        for (int y = 0; y < c.height; y++)
            for (int x = 0; x < c.width; x++)
                for (int z = 0; z < c.width; z++)
                    if (level.getBlockEntity(c.worldPosition.offset(x, y, z)) instanceof ApiaryBlockEntity part)
                        parts.add(part);
        return parts;
    }

    public int beesOut() {
        return controllerOrSelf().beesOut;
    }

    public int beeCapacity() {
        return parts().size() * BEES_PER_BLOCK;
    }

    /** Bees home in the whole hive, of {@code variant} or of any variant when null. */
    public int bees(@Nullable BeeVariant variant) {
        int count = 0;
        for (ApiaryBlockEntity part : parts())
            for (BeeVariant bee : part.bees)
                if (variant == null || bee == variant)
                    count++;
        return count;
    }

    /** Bees home and rested, ready to fly. */
    public int readyBees(@Nullable BeeVariant variant) {
        ApiaryBlockEntity hive = controllerOrSelf();
        if (hive.level != null) {
            long now = hive.level.getGameTime();
            hive.resting.removeIf(rest -> rest.until() <= now);
        }
        int ready = 0;
        for (BeeVariant each : BeeVariant.values()) {
            if (variant != null && each != variant)
                continue;
            int tired = (int) hive.resting.stream().filter(rest -> rest.variant() == each).count();
            ready += Math.max(0, bees(each) - tired);
        }
        return ready;
    }

    /** Bees home but resting after a trip, of any variant. */
    public int restingBees() {
        return bees(null) - readyBees(null);
    }

    /** A bee just home from a trip rests a while before it flies again. */
    public void rest(BeeVariant variant) {
        ApiaryBlockEntity hive = controllerOrSelf();
        if (hive.level != null)
            hive.resting.add(new Resting(variant, hive.level.getGameTime() + StickyConfig.REST_TICKS));
    }

    /** No more resting bees of a variant than there are at home (one may have been caged). */
    private void forgetRest(BeeVariant variant) {
        ApiaryBlockEntity hive = controllerOrSelf();
        long tired = hive.resting.stream().filter(rest -> rest.variant() == variant).count();
        for (int i = hive.resting.size() - 1; i >= 0 && tired > bees(variant); i--) {
            if (hive.resting.get(i).variant() == variant) {
                hive.resting.remove(i);
                tired--;
            }
        }
    }

    public Map<BeeVariant, Integer> beeCounts() {
        Map<BeeVariant, Integer> counts = new EnumMap<>(BeeVariant.class);
        for (ApiaryBlockEntity part : parts())
            for (BeeVariant bee : part.bees)
                counts.merge(bee, 1, Integer::sum);
        return counts;
    }

    /** Houses a bee in this part if it has room, else anywhere in the hive. */
    public boolean addBee(BeeVariant variant) {
        List<ApiaryBlockEntity> parts = new ArrayList<>(parts());
        parts.remove(this);
        parts.addFirst(this);
        for (ApiaryBlockEntity part : parts) {
            if (part.bees.size() < BEES_PER_BLOCK) {
                part.bees.add(variant);
                part.notifyUpdate();
                return true;
            }
        }
        return false;
    }

    public boolean takeBee(BeeVariant variant) {
        for (ApiaryBlockEntity part : parts()) {
            if (part.bees.remove(variant)) {
                part.notifyUpdate();
                forgetRest(variant);
                return true;
            }
        }
        return false;
    }

    private void releaseOwnBees(ServerLevel level) {
        for (BeeVariant bee : bees)
            Bees.release(level, Vec3.atCenterOf(worldPosition), bee);
        bees.clear();
    }

    // ---- interaction ----

    /** Caged bees go in, Bee Cages take a bee out, honey bottles and buckets fill the tank. */
    public InteractionResult useItem(Player player, InteractionHand hand, ItemStack held) {
        if (held.getItem() instanceof CagedBeeItem) {
            if (!level.isClientSide()) {
                if (!addBee(CagedBeeItem.variant(held)))
                    return InteractionResult.FAIL;
                level.playSound(null, worldPosition, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1, 1);
                if (!player.getAbilities().instabuild)
                    CagedBeeItem.exchange(player, hand, held, new ItemStack(StickyItems.BEE_CAGE));
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(StickyItems.BEE_CAGE)) {
            if (!level.isClientSide()) {
                BeeVariant bee = null;
                for (BeeVariant variant : BeeVariant.values())
                    if (bees(variant) > 0)
                        bee = variant;
                if (bee == null || !takeBee(bee))
                    return InteractionResult.FAIL;
                level.playSound(null, worldPosition, SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 1, 1);
                CagedBeeItem.exchange(player, hand, held, CagedBeeItem.of(bee));
            }
            return InteractionResult.SUCCESS;
        }
        boolean bottle = held.is(Items.HONEY_BOTTLE);
        boolean jelly = held.is(StickyFluids.ROYAL_JELLY_BUCKET);
        if (bottle || jelly || held.is(AllItems.HONEY_BUCKET)) {
            int mb = bottle ? 250 : 1000;
            net.minecraft.world.level.material.Fluid fluid = jelly ? StickyFluids.ROYAL_JELLY : AllFluids.HONEY;
            HoneyTank tank = honey();
            if (tank.capacityMillibuckets() - tank.millibuckets() < mb || !tank.accepts(fluid))
                return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                tank.fill(fluid, mb);
                level.playSound(null, worldPosition, bottle ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BUCKET_EMPTY,
                    SoundSource.BLOCKS, 1, 1);
                if (!player.getAbilities().instabuild)
                    CagedBeeItem.exchange(player, hand, held,
                        new ItemStack(bottle ? Items.GLASS_BOTTLE : Items.BUCKET));
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)) {
            if (!level.isClientSide()) {
                String name = held.getHoverName().getString();
                setAddress(name);
                level.playSound(null, worldPosition, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.6f, 1.2f);
                player.sendOverlayMessage(Component.translatable("create_sticky.hive.named", name));
            }
            return InteractionResult.SUCCESS;
        }
        // the hive has no screen: blocks go on it (to make it bigger), a Hive Link links itself to it
        return InteractionResult.PASS;
    }

    // ---- honey ----

    public HoneyTank honey() {
        return controllerOrSelf().honey;
    }

    private void onHoneyChanged() {
        setChanged();
        syncPending = true;
    }

    private void applyHoneySize(int blocks) {
        honey.setCapacity(blocks * HONEY_PER_BLOCK_MB * HoneyTank.MB);
        int over = honey.getFluid().getAmount() - honey.getMaxAmountPerStack();
        if (over > 0)
            honey.setFluid(honey.getFluid().copyWithAmount(honey.getMaxAmountPerStack()));
    }

    // ---- multiblock ----

    private ApiaryBlockEntity controllerOrSelf() {
        ApiaryBlockEntity c = getControllerBE();
        return c == null ? this : c;
    }

    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controller;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ApiaryBlockEntity getControllerBE() {
        if (isController() || !hasLevel())
            return this;
        return level.getBlockEntity(controller) instanceof ApiaryBlockEntity hive ? hive : null;
    }

    @Override
    public boolean isController() {
        return controller == null || worldPosition.equals(controller);
    }

    @Override
    public void setController(BlockPos newController) {
        if (level.isClientSide() && !isVirtual())
            return;
        if (newController.equals(controller))
            return;
        boolean wasController = isController();
        controller = newController;
        if (wasController && !isController())
            handOver();
        setChanged();
        sendData();
    }

    /** This part stopped being a controller: its packages and address move to the new one. */
    private void handOver() {
        if (level instanceof ServerLevel server)
            HiveDirectory.get(server.getServer()).remove(globalPos());
        if (level.getBlockEntity(controller) instanceof ApiaryBlockEntity next)
            moveContentsTo(next);
    }

    private void moveContentsTo(ApiaryBlockEntity next) {
        if (next.ownAddress().isEmpty() && !ownAddress().isEmpty()) {
            next.addressFilter = addressFilter;
            next.acceptsPackages = acceptsPackages;
        }
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty())
                continue;
            inventory.setItem(slot, ItemStack.EMPTY);
            if (!next.receive(stack, true))
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, stack);
        }
        next.notifyUpdate();
    }

    @Override
    public void removeController(boolean keepContents) {
        if (level.isClientSide())
            return;
        updateConnectivity = true;
        if (!keepContents)
            applyHoneySize(1);
        controller = null;
        width = 1;
        height = 1;
        setChanged();
        sendData();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            releaseOwnBees(server);
            HiveDirectory.get(server.getServer()).remove(globalPos());
            if (isController())
                for (ApiaryBlockEntity part : parts())
                    if (part != this) {
                        moveContentsTo(part);
                        break;
                    }
        }
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            level.removeBlockEntity(pos);
            ConnectivityHandler.splitMulti(this);
        }
    }

    @Override
    public BlockPos getLastKnownPos() {
        return lastKnownPos;
    }

    @Override
    public void preventConnectivityUpdate() {
        updateConnectivity = false;
    }

    @Override
    public void notifyMultiUpdated() {
        setChanged();
        sendData();
    }

    @Override
    public Direction.Axis getMainConnectionAxis() {
        return Direction.Axis.Y;
    }

    @Override
    public int getMaxLength(Direction.Axis longAxis, int width) {
        return longAxis == Direction.Axis.Y ? MAX_HEIGHT : MAX_WIDTH;
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void setHeight(int height) {
        this.height = height;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public void setWidth(int width) {
        this.width = width;
    }

    @Override
    public boolean hasTank() {
        return true;
    }

    /** Honey one hive block holds, in droplets. */
    @Override
    public int getTankSize(int tank) {
        return HONEY_PER_BLOCK_MB * HoneyTank.MB;
    }

    @Override
    public void setTankSize(int tank, int blocks) {
        applyHoneySize(blocks);
    }

    @Override
    public FluidTank getTank(int tank) {
        return honey;
    }

    @Override
    public FluidStack getFluid(int tank) {
        return honey.getFluid().copy();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        if (!isController())
            return super.createRenderBoundingBox();
        return super.createRenderBoundingBox().expandTowards(width - 1, height - 1, width - 1);
    }

    // ---- saving ----

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (updateConnectivity)
            view.putBoolean("Uninitialized", true);
        if (lastKnownPos != null)
            view.store("LastKnownPos", BlockPos.CODEC, lastKnownPos);
        if (!isController())
            view.store("Controller", BlockPos.CODEC, controller);
        if (isController()) {
            view.putInt("Width", width);
            view.putInt("Height", height);
        }
        honey.write(view.child("Honey"));
        view.store("Bees", BeeVariant.CODEC.listOf(), List.copyOf(bees));
        view.putLong("RetryAt", retryAt);
        if (carriedFrom != null && !clientPacket)
            view.store("CarriedFrom", GlobalPos.CODEC, carriedFrom);
        if (clientPacket)
            view.putInt("BeesOut", beesOut);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        BlockPos controllerBefore = controller;
        int widthBefore = width, heightBefore = height;
        super.read(view, clientPacket);
        updateConnectivity = view.getBooleanOr("Uninitialized", false);
        lastKnownPos = view.read("LastKnownPos", BlockPos.CODEC).orElse(null);
        controller = view.read("Controller", BlockPos.CODEC).orElse(null);
        if (isController()) {
            width = view.getIntOr("Width", 1);
            height = view.getIntOr("Height", 1);
            honey.setCapacity(width * width * height * HONEY_PER_BLOCK_MB * HoneyTank.MB);
        }
        view.child("Honey").ifPresent(honey::read);
        bees.clear();
        view.read("Bees", BeeVariant.CODEC.listOf()).ifPresent(bees::addAll);
        retryAt = view.getLongOr("RetryAt", 0);
        if (!clientPacket)
            carriedFrom = view.read("CarriedFrom", GlobalPos.CODEC).orElse(null);
        if (clientPacket) {
            beesOut = view.getIntOr("BeesOut", 0);
            invalidateRenderBoundingBox();
            // joined into or split from a bigger hive: draw the block again, its connected textures changed
            if (hasLevel() && (!java.util.Objects.equals(controllerBefore, controller) || widthBefore != width
                || heightBefore != height))
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 16);
        }
    }
}
