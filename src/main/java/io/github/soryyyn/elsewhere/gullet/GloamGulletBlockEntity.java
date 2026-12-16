package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import io.github.soryyyn.elsewhere.tether.TetherDeliveries;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Gullet, kept by the front block of its nine. While it is open it burns
 * {@link ElsewhereConfig#GULLET_UPKEEP_MB} of Gloam a second and, if it sends, passes one waiting package every 2 seconds on
 * to a Gullet on its channel, in any dimension ({@link GulletDirectory}), or to the player it is addressed to
 * ({@link TetherDeliveries}). A redstone signal, an empty tank or two empty
 * frequency slots close it.
 *
 * <p>A send loads the receiver's chunk for a few seconds; the stack only leaves once the receiver is there and takes
 * it, all on the server thread, so nothing is ever between two Gullets.
 */
public class GloamGulletBlockEntity extends SmartBlockEntity {
    /** What it is doing, for the goggles. The first three mean it is closed. */
    public enum Status {
        NO_CHANNEL, POWERED, NO_GLOAM, IDLE, SENDING, NO_RECEIVER, FULL, WAKING, NO_PLAYER;

        public boolean isOpen() {
            return ordinal() >= IDLE.ordinal();
        }
    }

    /** Keeps the receiving Gullet's chunk running for a few seconds after each send, also in an empty dimension. */
    public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
        CreateElsewhere.asResource("gullet"), new TicketType(ElsewhereConfig.GULLET_WAKE_TICKS, TicketType.FLAG_LOADING
            | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    private static final int SECOND = 20;
    private static final int SYNC_TICKS = 5;
    /** Where a belt stops a package before it hands it on, from the belt's end, and about how fast it got there. */
    private static final double BELT_END = 0.25, BELT_SPEED = 0.15;
    /** How large belts and Weighted Ejectors draw a package, next to one lying in the world. */
    public static final float CARRIED_SIZE = 0.75f;
    /** Where packages that fall into the pool in the next few ticks are, from the middle block's corner. */
    private static final AABB OVER_POOL = new AABB(-2, 0.75, -2, 3, 6, 3);
    /** In lazy ticks. */
    private static final int PACKAGERS_EVERY = 4;

    public final GulletInventory inventory = new GulletInventory(() -> direction().sends(), this::takesFromMachines,
        this::contentsChanged);
    private final GloamTank gloam = new GloamTank(ElsewhereConfig.GULLET_TANK_MB * GloamTank.MB, this::contentsChanged);
    private final GulletPackagers packagers = new GulletPackagers();
    private GulletFrequencyBehaviour frequency;
    private GulletModeBehaviour mode;

    private Status status = Status.NO_CHANNEL;
    /** How many other Gullets on the channel receive: counted on the server, synced for the goggles. */
    private int receivers;
    private @Nullable GlobalPos lastReceiver;
    private @Nullable GlobalPos waking;
    private int wakingTicks;
    private int sinceUpkeep, sinceSend, untilPackagers;
    /** The game time when what goes through the pool is through. Nothing else goes in or comes out until then. */
    private long busyUntil;
    private long nextFullTry;
    private boolean powered, syncPending, loading;

    /** The last stack that went in or came out, and how many did: the client plays each one when the count goes up. */
    private ItemStack passing = ItemStack.EMPTY;
    private boolean passingIn;
    private int passes;
    private @Nullable GulletLanding landing;
    private int landings;

    public GloamGulletBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_GULLET, pos, state);
        setLazyTickRate(5);
    }

    public static void register() {
    }

    /** The Gullet that has the block at {@code pos}, or null. */
    public static @Nullable GloamGulletBlockEntity at(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GloamGulletBlockEntity gullet ? gullet
            : GloamGulletEdgeBlock.gullet(level, pos, level.getBlockState(pos));
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(frequency = new GulletFrequencyBehaviour(this, this::settingsChanged));
        mode = new GulletModeBehaviour(this);
        mode.withCallback(value -> settingsChanged());
        behaviours.add(mode);
        behaviours.add(new DirectBeltInputBehaviour(this).setInsertionHandler((item, side, simulate) ->
            insert(worldPosition, item, side, simulate)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;
        updateOpen();
        if (status.isOpen()) {
            catchFalling(server);
            if (++sinceUpkeep >= SECOND) {
                sinceUpkeep = 0;
                gloam.drain(ElsewhereConfig.GULLET_UPKEEP_MB);
            }
            if (++sinceSend >= ElsewhereConfig.GULLET_SEND_TICKS && !isBusy())
                send(server);
        }
        if (syncPending && server.getGameTime() % SYNC_TICKS == 0) {
            syncPending = false;
            sendData();
        }
    }

    @Override
    public void initialize() {
        super.initialize();
        powered = hasSignal();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        powered = hasSignal();
        if (!(level instanceof ServerLevel server))
            return;
        if (--untilPackagers <= 0) {
            untilPackagers = PACKAGERS_EVERY;
            packagers.find(server, center());
        }
        takeForPlayers();
        updateDirectory();
    }

    private void takeForPlayers() {
        if (level instanceof ServerLevel server && takesFromMachines() && direction().sends()
            && inventory.hasRoomForPlayers()) {
            ItemStack box = packagers.takeForPlayer(server.getServer(), channel());
            if (!box.isEmpty())
                inventory.insertExist(box);
        }
    }

    private void updateOpen() {
        Status closed = channel().isEmpty() ? Status.NO_CHANNEL : powered ? Status.POWERED
            : gloam.millibuckets() < ElsewhereConfig.GULLET_UPKEEP_MB ? Status.NO_GLOAM : null;
        if (closed != null)
            setStatus(closed);
        else if (!status.isOpen())
            setStatus(Status.IDLE);
    }

    private void setStatus(Status status) {
        if (this.status == status)
            return;
        boolean toggled = this.status.isOpen() != status.isOpen();
        this.status = status;
        setChanged();
        syncPending = true;
        if (toggled) {
            showOpen(status.isOpen());
            updateDirectory();
        }
    }

    /** Opens or closes all nine blocks. */
    private void showOpen(boolean open) {
        BlockPos center = center();
        for (GulletPart part : GulletPart.values()) {
            BlockState state = level.getBlockState(part.from(center));
            if (state.is(ElsewhereBlocks.GLOAM_GULLET_EDGE) || part.from(center).equals(worldPosition))
                level.setBlock(part.from(center), state.setValue(GloamGulletBlock.OPEN, open), Block.UPDATE_CLIENTS);
        }
        level.playSound(null, center, open ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
            SoundSource.BLOCKS, 0.7f, 0.6f);
    }

    private boolean hasSignal() {
        BlockPos center = center();
        for (GulletPart part : GulletPart.values())
            if (level.hasNeighborSignal(part.from(center)))
                return true;
        return false;
    }

    /** Sends the next waiting package: to its player first, so that one who is away never holds up the rest. */
    private void send(ServerLevel server) {
        boolean forPlayer = false;
        int next = -1;
        for (int slot : direction().sends() ? inventory.waitingSlots() : List.<Integer>of()) {
            ItemStack stack = inventory.getItem(slot);
            String player = PlayerAddress.name(PackageItem.getAddress(stack));
            if (player == null) {
                next = next < 0 ? slot : next;
                continue;
            }
            forPlayer = true;
            if (TetherDeliveries.deliver(server.getServer(), player, channel(), stack)) {
                sent(stack);
                inventory.sent(slot, ItemStack.EMPTY);
                return;
            }
        }
        if (next >= 0) {
            send(server, next);
            return;
        }
        waking = null;
        if (forPlayer)
            blocked(Status.NO_PLAYER);
        else
            setStatus(Status.IDLE);
    }

    private void sent(ItemStack stack) {
        pass(stack, true);
        sinceSend = 0;
        setStatus(Status.SENDING);
    }

    /**
     * Sends the waiting stack in {@code slot} to the first Gullet, in the order of the mode, that takes any of it. One that isn't
     * loaded is woken and waited for. One that was full when it unloaded still is: it can only empty while it is
     * loaded, so it is woken now and then to do that.
     */
    private void send(ServerLevel server, int slot) {
        GlobalPos here = globalPos();
        GulletDirectory directory = GulletDirectory.get(server.getServer());
        List<GulletDirectory.Entry> entries = directory.receivers(channel(), here);
        if (entries.isEmpty()) {
            blocked(Status.NO_RECEIVER);
            return;
        }
        ItemStack stack = inventory.getItem(slot);
        List<GlobalPos> order = mode.split().order(entries.stream().map(GulletDirectory.Entry::pos).toList(), here,
            lastReceiver, new Random(server.getRandom().nextLong()));
        // the one being woken keeps its turn: a new random order each tick would wake them all
        if (waking != null && order.remove(waking))
            order.addFirst(waking);
        for (GlobalPos pos : order) {
            ServerLevel there = server.getServer().getLevel(pos.dimension());
            if (there == null)
                continue;
            if (!isReady(there, pos)) {
                boolean full = entries.stream().anyMatch(entry -> entry.pos().equals(pos) && entry.full());
                if (full && !pos.equals(waking)) {
                    if (server.getGameTime() < nextFullTry)
                        continue;
                    nextFullTry = server.getGameTime() + ElsewhereConfig.GULLET_RETRY_FULL_TICKS;
                }
                if (!wake(there, pos))
                    continue;
                setStatus(Status.WAKING);
                return;
            }
            wakingDone(pos);
            if (!(there.getBlockEntity(pos.pos()) instanceof GloamGulletBlockEntity receiver)) {
                directory.remove(pos);
                continue;
            }
            if (receiver.isBusy() && receiver.receives() && !receiver.inventory.isFull())
                return;
            ItemStack left = receiver.receive(stack, channel());
            if (left.getCount() == stack.getCount())
                continue;
            there.getChunkSource().addTicketWithRadius(TICKET, ChunkPos.containing(pos.pos()), 2);
            sent(stack);
            inventory.sent(slot, left);
            lastReceiver = pos;
            return;
        }
        blocked(Status.FULL);
    }

    /** Takes packages that are about to hit the pool while they are still in the air, so that they never land. */
    private void catchFalling(ServerLevel server) {
        if (!direction().sends())
            return;
        for (PackageEntity box : server.getEntitiesOfClass(PackageEntity.class, OVER_POOL.move(center()))) {
            if (box.onGround() || box.isPassenger())
                continue;
            Vec3 pos = box.position(), motion = box.getDeltaMovement();
            for (int i = 0; i < ElsewhereConfig.GULLET_CATCH_TICKS; i++) {
                Vec3 next = pos.add(motion);
                if (next.y < pos.y && hitsPool(pos, next)) {
                    take(box, box.box, box.position(), box.getDeltaMovement(), box.getYRot());
                    break;
                }
                pos = next;
                // as LivingEntity falls
                motion = new Vec3(motion.x * 0.91, (motion.y - 0.08) * 0.98, motion.z * 0.91);
            }
        }
    }

    /**
     * Takes a package a Weighted Ejector threw, shortly before it hits the pool. At the end of its flight the ejector
     * would replace it with a new entity, turned some random way.
     */
    public static boolean catchThrown(EjectorItemEntity thrown) {
        if (!(thrown.level() instanceof ServerLevel level) || thrown.launcher == null
            || !PackageItem.isPackage(thrown.getItem()))
            return false;
        Vec3 now = thrown.getLaunchedItemLocation(thrown.progress), pos = now;
        for (int i = 1; i <= ElsewhereConfig.GULLET_CATCH_TICKS; i++) {
            Vec3 next = thrown.getLaunchedItemLocation(thrown.progress + i);
            BlockHitResult hit = clip(level, pos, next);
            if (hit.getType() != HitResult.Type.MISS) {
                GloamGulletBlockEntity gullet = at(level, hit.getBlockPos());
                return gullet != null && gullet.direction().sends() && gullet.hitsPool(pos, next)
                    && gullet.take(thrown, thrown.getItem(), now, thrown.getLaunchedItemLocation(thrown.progress + 1)
                        .subtract(now), 0);
            }
            pos = next;
        }
        return false;
    }

    private static BlockHitResult clip(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
            CollisionContext.empty()));
    }

    private boolean hitsPool(Vec3 from, Vec3 to) {
        BlockHitResult hit = clip(level, from, to);
        Vec3 off = hit.getLocation().subtract(Vec3.atBottomCenterOf(center()));
        return hit.getType() != HitResult.Type.MISS && hit.getDirection() == Direction.UP
            && Math.max(Math.abs(off.x), Math.abs(off.z)) < GloamGulletShapes.POOL_RADIUS / 16
            && Math.abs(off.y - GloamGulletShapes.POOL_HEIGHT / 16) < 0.01;
    }

    /** Takes in a package that lies in the open pool already: it was thrown in while there was no room, say. */
    void swallow(PackageEntity box) {
        boolean onRim = box.getY() >= center().getY() + GloamGulletShapes.RIM_HEIGHT / 16 && box.onGround();
        if (!onRim)
            take(box, box.box, box.position(), box.getDeltaMovement(), box.getYRot());
    }

    private boolean take(Entity entity, ItemStack box, Vec3 pos, Vec3 motion, float yaw) {
        if (entity.isRemoved() || !status.isOpen() || inventory.insertExist(box) == 0)
            return false;
        // the packet goes out before the entity's removal: the client looks up where it saw the package last
        land(new GulletLanding(entity.getId(), box.copy(), pos.subtract(Vec3.atLowerCornerOf(center())), motion, yaw, 1));
        entity.discard();
        return true;
    }

    /**
     * What belts, funnels and ejectors put in at {@code block}. From above it falls into the pool there, from the side it
     * slides in over the rim.
     *
     * @param side the way it moves, or up from above
     */
    ItemStack insert(BlockPos block, TransportedItemStack item, Direction side, boolean simulate) {
        ItemStack stack = item.stack;
        if (!takesFromMachines())
            return stack;
        int count = simulate ? inventory.countSpace(stack, stack.getCount()) : inventory.insertExist(stack);
        if (count > 0 && !simulate && side != Direction.DOWN) {
            Vec3 at = Vec3.atBottomCenterOf(block.subtract(center())), way = side.getUnitVec3();
            boolean above = side == Direction.UP;
            land(new GulletLanding(-1, stack.copyWithCount(1), above ? at.add(0, 1, 0)
                : at.subtract(way.scale(0.5 + BELT_END)).add(0, GloamGulletShapes.RIM_HEIGHT / 16, 0),
                above ? new Vec3(0, -0.3, 0) : way.scale(BELT_SPEED), -90 - item.angle, CARRIED_SIZE));
        }
        return stack.copyWithCount(stack.getCount() - count);
    }

    /**
     * Sent at once and not with the next sync: the entity's removal is, and nothing would be there in between. If the
     * package can go on right away, the same packet says so and it never stops over the pool.
     */
    private void land(GulletLanding landing) {
        this.landing = landing;
        landings++;
        if (!(level instanceof ServerLevel server))
            return;
        if (sinceSend >= ElsewhereConfig.GULLET_SEND_TICKS && !isBusy())
            send(server);
        keepBusy(ElsewhereConfig.GULLET_SETTLE_TICKS);
        level.playSound(null, center(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.5f, 0.5f);
        for (ServerPlayer player : PlayerLookup.tracking(server, worldPosition))
            player.connection.send(getUpdatePacket());
    }

    private void blocked(Status status) {
        setStatus(status);
        sinceSend -= ElsewhereConfig.GULLET_RETRY_TICKS;
    }

    /** {@code Level.isLoaded} is true before the chunk is there, and then looking into it makes the server wait. */
    static boolean isReady(ServerLevel level, GlobalPos pos) {
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.pos().getX()),
            SectionPos.blockToSectionCoord(pos.pos().getZ())) != null;
    }

    /** Loads the Gullet at {@code pos}; false once it took too long, so the next one gets its turn. */
    private boolean wake(ServerLevel there, GlobalPos pos) {
        if (!pos.equals(waking)) {
            waking = pos;
            wakingTicks = 0;
        }
        there.getChunkSource().addTicketWithRadius(TICKET, ChunkPos.containing(pos.pos()), 2);
        return ++wakingTicks < ElsewhereConfig.GULLET_WAKE_TICKS;
    }

    private void wakingDone(GlobalPos pos) {
        if (pos.equals(waking))
            waking = null;
    }

    /** Takes what fits of a stack sent on {@code channel}; returns the rest, all of it while this Gullet is closed. */
    private ItemStack receive(ItemStack stack, GulletChannel channel) {
        if (!receives() || !channel.equals(channel()))
            return stack;
        ItemStack left = inventory.arrive(stack);
        if (left.getCount() < stack.getCount())
            pass(stack, false);
        return left;
    }

    private void pass(ItemStack stack, boolean in) {
        passing = stack.copyWithCount(1);
        passingIn = in;
        passes++;
        keepBusy(in ? ElsewhereConfig.GULLET_IN_TICKS
            : ElsewhereConfig.GULLET_OUT_TICKS + ElsewhereConfig.GULLET_SEEN_TICKS);
        syncPending = true;
        if (level != null)
            level.playSound(null, center(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.15f, in ? 0.5f : 0.7f);
    }

    /** Whether a package put in now can go on at once. Until then machines keep theirs, so that they queue on the belt. */
    private boolean takesFromMachines() {
        if (!status.isOpen() || isBusy())
            return false;
        // all that wait are for players who can't be reached, and the others go past them
        return status == Status.NO_PLAYER
            || sinceSend >= ElsewhereConfig.GULLET_SEND_TICKS && inventory.count(true) == 0;
    }

    private boolean isBusy() {
        return level.getGameTime() < busyUntil;
    }

    private void keepBusy(int ticks) {
        if (level != null)
            busyUntil = Math.max(busyUntil, level.getGameTime() + ticks);
    }

    public GlobalPos globalPos() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public BlockPos center() {
        return GloamGulletBlock.center(worldPosition, getBlockState());
    }

    public GulletChannel channel() {
        return frequency.channel();
    }

    public GulletFrequencyBehaviour frequency() {
        return frequency;
    }

    public GulletModeBehaviour mode() {
        return mode;
    }

    public GulletDirection direction() {
        return mode.get();
    }

    public GloamTank gloam() {
        return gloam;
    }

    public Status status() {
        return status;
    }

    public int receivers() {
        return receivers;
    }

    public boolean receives() {
        return status.isOpen() && direction().receives();
    }

    public ItemStack passing() {
        return passing;
    }

    public boolean passingIn() {
        return passingIn;
    }

    public int passes() {
        return passes;
    }

    /** The last package that fell into the pool; {@link #landings} tells when there is a new one. */
    public @Nullable GulletLanding landing() {
        return landing;
    }

    public int landings() {
        return landings;
    }

    /**
     * Gives the player everything that arrived. When nothing did, the packages that wait for players instead: one
     * addressed to a name nobody has would never leave.
     */
    public InteractionResult takeOut(Player player) {
        List<Integer> slots = inventory.count(false) > 0 ? inventory.arrivedSlots() : inventory.slotsForPlayers();
        if (player.isSpectator() || slots.isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            for (int slot : slots) {
                ItemStack stack = inventory.getItem(slot);
                inventory.setItem(slot, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
            }
            level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3f, 1);
        }
        return InteractionResult.SUCCESS;
    }

    private void contentsChanged() {
        if (loading || level == null)
            return;
        setChanged();
        syncPending = true;
    }

    private void settingsChanged() {
        if (level == null || level.isClientSide())
            return;
        waking = null;
        updateOpen();
        updateDirectory();
        notifyUpdate();
    }

    private void updateDirectory() {
        if (!(level instanceof ServerLevel server) || isRemoved())
            return;
        GulletDirectory directory = GulletDirectory.get(server.getServer());
        GulletDirectory.Entry before = directory.get(globalPos());
        List<String> players = inventory.slotsForPlayers().stream()
            .map(slot -> PlayerAddress.name(PackageItem.getAddress(inventory.getItem(slot)))).distinct().toList();
        directory.update(new GulletDirectory.Entry(globalPos(), channel(), status.isOpen() ? Status.IDLE : status,
            direction(), inventory.isFull(), gloam.millibuckets(), inventory.count(true), packagers.networks(),
            packagers.links(server, before == null ? List.of() : before.links()), players));
        int now = directory.receivers(channel(), globalPos()).size();
        if (now != receivers) {
            receivers = now;
            syncPending = true;
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            GulletDirectory.get(server.getServer()).remove(globalPos());
            Containers.dropContents(level, pos, inventory);
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(center()).inflate(2, 0, 2).expandTowards(0, 3, 0);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        gloam.write(view.child("Gloam"));
        inventory.write(view);
        view.putString("Status", status.name());
        if (lastReceiver != null)
            view.store("LastReceiver", GlobalPos.CODEC, lastReceiver);
        if (clientPacket) {
            view.putInt("Receivers", receivers);
            view.putInt("Passes", passes);
            view.putInt("Landings", landings);
            if (landing != null)
                view.store("Landing", GulletLanding.CODEC, landing);
            view.putBoolean("PassingIn", passingIn);
            if (!passing.isEmpty())
                view.store("Passing", ItemStack.CODEC, passing);
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        loading = true;
        view.child("Gloam").ifPresent(gloam::read);
        inventory.read(view);
        loading = false;
        String name = view.getStringOr("Status", "");
        for (Status value : Status.values())
            if (value.name().equals(name))
                status = value;
        lastReceiver = view.read("LastReceiver", GlobalPos.CODEC).orElse(null);
        if (clientPacket) {
            receivers = view.getIntOr("Receivers", 0);
            passes = view.getIntOr("Passes", 0);
            landings = view.getIntOr("Landings", 0);
            landing = view.read("Landing", GulletLanding.CODEC).orElse(null);
            passingIn = view.getBooleanOr("PassingIn", false);
            passing = view.read("Passing", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        }
        // last: the client's behaviours look at what was just read
        super.read(view, clientPacket);
    }
}
