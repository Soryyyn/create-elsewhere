package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.equipment.clipboard.ClipboardCloneable;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import io.github.soryyyn.elsewhere.tether.TetherDeliveries;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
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
 * A Gloam Gullet, kept by the front block of its nine. A bucket of Gloam opens it for good; a redstone signal closes it.
 * If it sends, it passes one waiting package every 2 seconds on to another Gullet that takes it, in any dimension
 * ({@link GulletDirectory}): one with the same two items, or, without items, one with the package's address. A package
 * addressed to a player goes to them instead ({@link TetherDeliveries}).
 *
 * <p>A send loads the receiver's chunk for a few seconds; the stack only leaves once the receiver is there and takes
 * it, all on the server thread, so nothing is ever between two Gullets.
 */
public class GloamGulletBlockEntity extends SmartBlockEntity implements ExtendedMenuProvider<BlockPos>,
    ClipboardCloneable {
    /** What it is doing, for the goggles. The first three mean it is closed. */
    public enum Status {
        NO_GLOAM, POWERED, UNSET, IDLE, SENDING, NO_RECEIVER, FULL, WAKING, NO_PLAYER;

        public boolean isOpen() {
            return ordinal() >= IDLE.ordinal();
        }
    }

    /** Keeps the receiving Gullet's chunk running for a few seconds after each send, also in an empty dimension. */
    public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
        CreateElsewhere.asResource("gullet"), new TicketType(ElsewhereConfig.GULLET_WAKE_TICKS, TicketType.FLAG_LOADING
            | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    public static final int MAX_ADDRESS = 64;
    private static final int SYNC_TICKS = 5;
    /** How many packages that fell in or out between two syncs are shown. */
    private static final int SHOWN_AT_ONCE = 8;
    /** Where a belt stops a package before it hands it on, from the belt's end, and about how fast it got there. */
    private static final double BELT_END = 0.25, BELT_SPEED = 0.15;
    /** How large belts and Weighted Ejectors draw a package, next to one lying in the world. */
    public static final float CARRIED_SIZE = 0.75f;
    /** Where packages that fall into the pool in the next few ticks are, from the middle block's corner. */
    private static final AABB OVER_POOL = new AABB(-2, 0.75, -2, 3, 6, 3);
    /** In lazy ticks. */
    private static final int PACKAGERS_EVERY = 4;

    public final GulletInventory inventory = new GulletInventory(() -> direction().sends(), this::contentsChanged);
    private final List<SidedItemInventory> faces = GulletFace.of(() -> isRemoved() ? null : this, worldPosition);
    private final GulletPackagers packagers = new GulletPackagers();
    private GulletFrequencyBehaviour frequency;
    private GulletDirection direction = GulletDirection.BOTH;
    private GulletSplit split = GulletSplit.ROUND_ROBIN;
    private String address = "";
    private boolean active;

    private Status status = Status.NO_GLOAM;
    /** How many other Gullets on the channel receive: counted on the server, synced for the goggles. */
    private int receivers;
    /** The address of the first package that nobody takes, while the status is {@link Status#NO_RECEIVER}. */
    private String unsent = "";
    private @Nullable GlobalPos lastReceiver;
    private @Nullable GlobalPos waking;
    private int wakingTicks;
    private int sinceSend, untilPackagers;
    /** When to wake a Gullet again that was full when it unloaded. */
    private final Map<GlobalPos, Long> fullTries = new HashMap<>();
    private boolean powered, syncPending, loading;

    /** How many packages this Gullet sent and how many it received, for the rings on the pool. */
    private int sent, received;
    /** The last packages that fell in or out, and how many did: the client plays the ones it hasn't seen. */
    private final List<GulletLanding> lastLandings = new ArrayList<>();
    private final List<GulletDrop> lastDrops = new ArrayList<>();
    private int landings, drops;

    /** The package on its way down to what is below. It stays in its slot until that has taken it. */
    private @Nullable GulletDrop falling;
    private int fallingTicks;
    private boolean hasOutlet;

    /** Which waiting slots were filled before the last change, and where a machine is changing them right now. */
    private final boolean[] filled = new boolean[GulletInventory.WAITING_SLOTS];
    private BlockPos machineAt = BlockPos.ZERO;
    private @Nullable Direction machineSide;

    public GloamGulletBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_GULLET, pos, state);
        setLazyTickRate(5);
    }

    public static void register() {
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(frequency = new GulletFrequencyBehaviour(this, this::settingsChanged));
        behaviours.add(new DirectBeltInputBehaviour(this).setInsertionHandler((item, side, simulate) ->
            insert(worldPosition, item, side, simulate)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;
        updateOpen();
        if (falling != null)
            fall(falling);
        if (status.isOpen()) {
            if (falling == null)
                dropNext();
            catchFalling(server);
            sinceSend++;
            if (canSend())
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
        takeForPlayers(server);
        updateDirectory();
        boolean had = hasOutlet;
        hasOutlet = GulletOutlet.below(level, center()) != null;
        syncPending |= had != hasOutlet;
    }

    private void takeForPlayers(ServerLevel server) {
        if (!status.isOpen() || !direction.sends() || !inventory.hasRoomForPlayers())
            return;
        ItemStack box = packagers.takeForPlayer(server.getServer(), channel());
        if (!box.isEmpty())
            inventory.insertExist(box);
    }

    /** Lets the next package that arrived fall out below, if something there takes it. */
    private void dropNext() {
        inventory.moveUp();
        ItemStack next = inventory.getItem(GulletInventory.ARRIVED);
        GulletOutlet outlet = next.isEmpty() ? null : GulletOutlet.below(level, center());
        if (outlet == null || !outlet.hasRoom(next.copyWithCount(1)))
            return;
        float depth = outlet.depth(center());
        falling = new GulletDrop(next.copyWithCount(1), depth, outlet.liesOn(), Mth.ceil(Math.sqrt((depth + 0.4) / 0.025)));
        fallingTicks = 0;
        addTo(lastDrops, falling);
        drops++;
        level.playSound(null, center().below(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.15f, 0.9f);
        syncNow();
    }

    /** If what was below is gone by now, it falls into the world. */
    private void fall(GulletDrop drop) {
        ItemStack box = drop.stack(), in = inventory.getItem(GulletInventory.ARRIVED);
        if (!ItemStack.isSameItemSameComponents(box, in)) {
            falling = null;
            return;
        }
        if (++fallingTicks < drop.ticks())
            return;
        GulletOutlet outlet = GulletOutlet.below(level, center());
        if (outlet == null)
            level.addFreshEntity(PackageEntity.fromItemStack(level,
                Vec3.atBottomCenterOf(center()).subtract(0, Math.max(1, drop.depth()), 0), box.copy()));
        else if (!outlet.take(box))
            return;
        falling = null;
        inventory.gone(GulletInventory.ARRIVED, in.copyWithCount(in.getCount() - 1));
    }

    private void updateOpen() {
        Status closed = !active ? Status.NO_GLOAM : powered ? Status.POWERED
            : !direction.sends() && !canBeFound() ? Status.UNSET : null;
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

    /** Sends the first waiting package that somebody takes: one that nobody takes doesn't hold up the others. */
    private void send(ServerLevel server) {
        Status blocked = null;
        for (int slot = 0; slot < GulletInventory.WAITING_SLOTS && direction.sends(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty())
                continue;
            Status now = send(server, slot, stack);
            if (now == Status.SENDING || now == Status.WAKING) {
                setStatus(now);
                return;
            }
            if (blocked == null) {
                blocked = now;
                String to = PackageItem.getAddress(stack);
                syncPending |= !unsent.equals(to);
                unsent = to;
            }
        }
        if (blocked == null) {
            waking = null;
            setStatus(Status.IDLE);
        } else {
            setStatus(blocked);
            sinceSend -= ElsewhereConfig.GULLET_RETRY_TICKS;
        }
    }

    /**
     * Sends a waiting stack to the first Gullet, in the order of the split, that takes any of it. One that isn't loaded
     * is woken and waited for. One that was full when it unloaded still is: it can only empty while it is loaded, so it
     * is woken now and then to do that.
     */
    private Status send(ServerLevel server, int slot, ItemStack stack) {
        String player = PlayerAddress.name(PackageItem.getAddress(stack));
        if (player != null) {
            if (!TetherDeliveries.deliver(server.getServer(), player, channel(), stack))
                return Status.NO_PLAYER;
            inventory.gone(slot, ItemStack.EMPTY);
            return sentOn();
        }
        GlobalPos here = globalPos();
        GulletDirectory directory = GulletDirectory.get(server.getServer());
        List<GulletDirectory.Entry> entries = directory.receivers(channel(), stack, here);
        if (entries.isEmpty())
            return Status.NO_RECEIVER;
        List<GlobalPos> order = split.order(entries.stream().map(GulletDirectory.Entry::pos).toList(), here,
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
                    if (server.getGameTime() < fullTries.getOrDefault(pos, 0L))
                        continue;
                    fullTries.put(pos, server.getGameTime() + ElsewhereConfig.GULLET_RETRY_FULL_TICKS);
                }
                if (!wake(there, pos))
                    continue;
                return Status.WAKING;
            }
            wakingDone(pos);
            if (!(there.getBlockEntity(pos.pos()) instanceof GloamGulletBlockEntity receiver)) {
                directory.remove(pos);
                continue;
            }
            ItemStack left = receiver.receive(stack, channel());
            if (left.getCount() == stack.getCount())
                continue;
            there.getChunkSource().addTicketWithRadius(TICKET, ChunkPos.containing(pos.pos()), 2);
            inventory.gone(slot, left);
            fullTries.remove(pos);
            lastReceiver = pos;
            return sentOn();
        }
        return Status.FULL;
    }

    private Status sentOn() {
        pass(true);
        sinceSend = 0;
        return Status.SENDING;
    }

    /** Takes packages that are about to hit the pool while they are still in the air, so that they never land. */
    private void catchFalling(ServerLevel server) {
        if (!direction.sends())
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

    /** The Gullet that has the block at {@code pos}, or null. */
    public static @Nullable GloamGulletBlockEntity at(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GloamGulletBlockEntity gullet ? gullet
            : GloamGulletEdgeBlock.gullet(level, pos, level.getBlockState(pos));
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
        int count = simulate ? inventory.countSpace(stack, stack.getCount()) : inventory.insertExist(stack);
        if (count > 0 && !simulate && side != Direction.DOWN)
            land(putIn(stack, block, side, item.angle));
        return stack.copyWithCount(stack.getCount() - count);
    }

    /** @param side the way it moves, or up from above */
    private GulletLanding putIn(ItemStack stack, BlockPos block, Direction side, int angle) {
        Vec3 at = Vec3.atBottomCenterOf(block.subtract(center())), way = side.getUnitVec3();
        boolean above = side == Direction.UP;
        return new GulletLanding(-1, stack.copyWithCount(1), above ? at.add(0, 1, 0)
            : at.subtract(way.scale(0.5 + BELT_END)).add(0, GloamGulletShapes.RIM_HEIGHT / 16, 0),
            above ? new Vec3(0, -0.3, 0) : way.scale(BELT_SPEED), -90 - angle, CARRIED_SIZE);
    }

    /** The Gullet's slots at one side of its front block. */
    public SidedItemInventory inventory(@Nullable Direction side) {
        return GulletFace.at(faces, side);
    }

    /** Runs a change that a machine at {@code side} of {@code block} makes to the slots. */
    void changeFrom(BlockPos block, @Nullable Direction side, Runnable change) {
        machineAt = block;
        machineSide = side;
        change.run();
        machineSide = null;
    }

    /** Shows what hoppers, chutes and funnels put in: they work on the slots and don't tell the Gullet. */
    private void noticeMachines() {
        for (int slot = 0; slot < filled.length; slot++) {
            ItemStack now = inventory.getItem(slot);
            if (!filled[slot] && !now.isEmpty() && machineSide != null && machineSide != Direction.DOWN)
                addLanding(putIn(now, machineAt, machineSide == Direction.UP ? machineSide
                    : machineSide.getOpposite(), 0));
            filled[slot] = !now.isEmpty();
        }
    }

    private void addLanding(GulletLanding landing) {
        landings++;
        addTo(lastLandings, landing);
    }

    private static <T> void addTo(List<T> last, T item) {
        last.add(item);
        if (last.size() > SHOWN_AT_ONCE)
            last.removeFirst();
    }

    /**
     * Synced at once and not with the next sync: the entity's removal is, and nothing would be there in between.
     */
    private void land(GulletLanding landing) {
        addLanding(landing);
        if (!(level instanceof ServerLevel server))
            return;
        if (canSend())
            send(server);
        level.playSound(null, center(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.5f, 0.5f);
        syncNow();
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

    /** Takes what fits of a stack sent on {@code channel}; returns the rest, all of it if it isn't for this Gullet. */
    private ItemStack receive(ItemStack stack, GulletChannel channel) {
        GulletDirectory.Entry here = GulletDirectory.get(level.getServer()).get(globalPos());
        if (here == null || !here.takes(channel, stack))
            return stack;
        ItemStack left = inventory.arrive(stack);
        if (left.getCount() < stack.getCount())
            pass(false);
        return left;
    }

    private void pass(boolean in) {
        if (in)
            sent++;
        else
            received++;
        syncPending = true;
        if (level != null)
            level.playSound(null, center(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.15f, in ? 0.5f : 0.7f);
    }

    /** It sends faster while packages pile up. */
    private boolean canSend() {
        return sinceSend >= (inventory.count(true) > 1 ? ElsewhereConfig.GULLET_SEND_MANY_TICKS
            : ElsewhereConfig.GULLET_SEND_TICKS);
    }

    private void syncNow() {
        if (level instanceof ServerLevel server)
            for (ServerPlayer player : PlayerLookup.tracking(server, worldPosition))
                player.connection.send(getUpdatePacket());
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

    public GulletDirection direction() {
        return direction;
    }

    public GulletSplit split() {
        return split;
    }

    public void setMode(GulletDirection direction, GulletSplit split) {
        this.direction = direction;
        this.split = split;
        settingsChanged();
    }

    public String address() {
        return address;
    }

    public void setAddress(String address) {
        String trimmed = address.trim();
        this.address = trimmed.length() > MAX_ADDRESS ? trimmed.substring(0, MAX_ADDRESS) : trimmed;
        settingsChanged();
    }

    /** The address of the package that nobody takes. */
    public String unsent() {
        return unsent;
    }

    public boolean isActive() {
        return active;
    }

    /** What a bucket of Gloam does: from now on it opens. */
    public void activate() {
        active = true;
        settingsChanged();
    }

    /** Whether others can send to it: they need its items or its address. */
    private boolean canBeFound() {
        return !channel().isEmpty() || !address.isBlank();
    }

    public Status status() {
        return status;
    }

    public int receivers() {
        return receivers;
    }

    public boolean receives() {
        return status.isOpen() && direction.receives() && canBeFound();
    }

    public int sent() {
        return sent;
    }

    public int received() {
        return received;
    }

    /** The last packages that fell into the pool; {@link #landings} tells how many there were. */
    public List<GulletLanding> lastLandings() {
        return lastLandings;
    }

    public int landings() {
        return landings;
    }

    /** The last packages that fell out below; {@link #drops} tells how many there were. */
    public List<GulletDrop> lastDrops() {
        return lastDrops;
    }

    public int drops() {
        return drops;
    }

    /** Whether something below takes packages from above. */
    public boolean hasOutlet() {
        return hasOutlet;
    }

    /**
     * A click with something in hand: Gloam wakes a closed Gullet, a Gloam Tether takes over its link, anything else opens
     * the screen.
     */
    InteractionResult useItem(Player player, InteractionHand hand, ItemStack held) {
        if (held.is(AllItems.WRENCH))
            return InteractionResult.PASS;
        if (GloamTetherItem.link(held, channel())) {
            level.playSound(player, center(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.8f, 0.8f);
            return InteractionResult.SUCCESS;
        }
        if (active || !GloamTank.holdsBucket(held))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            GloamTank.emptyBucket(level, worldPosition, player, hand, held);
            activate();
        }
        return InteractionResult.SUCCESS;
    }

    InteractionResult openScreen(Player player) {
        if (!level.isClientSide())
            player.openMenu(this);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return worldPosition;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new GulletMenu(id, playerInventory, this);
    }

    @Override
    public String getClipboardKey() {
        return "GloamGullet";
    }

    @Override
    public boolean writeToClipboard(ValueOutput view, Direction side) {
        writeSettings(view);
        return true;
    }

    @Override
    public boolean readFromClipboard(ValueInput view, Player player, Direction side, boolean simulate) {
        if (!simulate) {
            readSettings(view);
            settingsChanged();
        }
        return true;
    }

    private void writeSettings(ValueOutput view) {
        view.putString("Address", address);
        view.putString("Direction", direction.name());
        view.putString("Split", split.name());
    }

    private void readSettings(ValueInput view) {
        address = view.getStringOr("Address", "");
        direction = read(view, "Direction", GulletDirection.BOTH);
        split = read(view, "Split", GulletSplit.ROUND_ROBIN);
    }

    private static <E extends Enum<E>> E read(ValueInput view, String key, E fallback) {
        String name = view.getStringOr(key, "");
        return Arrays.stream(fallback.getDeclaringClass().getEnumConstants())
            .filter(value -> value.name().equals(name)).findFirst().orElse(fallback);
    }

    private void contentsChanged() {
        if (loading || level == null)
            return;
        if (!level.isClientSide())
            noticeMachines();
        setChanged();
        syncPending = true;
    }

    private void settingsChanged() {
        if (level == null || level.isClientSide())
            return;
        waking = null;
        fullTries.clear();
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
        directory.update(new GulletDirectory.Entry(globalPos(), channel(), address, status.isOpen() ? Status.IDLE : status,
            direction, inventory.isFull(), packagers.networks(),
            packagers.links(server, before == null ? List.of() : before.links()), players));
        int now = directory.count(channel(), globalPos());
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
        return new AABB(center()).inflate(2, 0, 2).expandTowards(0, 3, 0)
            .expandTowards(0, -ElsewhereConfig.GULLET_DROP_BLOCKS - 1, 0);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        writeSettings(view);
        view.putBoolean("Active", active);
        inventory.write(view);
        view.putString("Status", status.name());
        if (lastReceiver != null)
            view.store("LastReceiver", GlobalPos.CODEC, lastReceiver);
        if (clientPacket) {
            view.putInt("Receivers", receivers);
            view.putString("Unsent", unsent);
            view.putInt("Sent", sent);
            view.putInt("Received", received);
            view.putInt("Landings", landings);
            view.store("LastLandings", GulletLanding.CODEC.listOf(), List.copyOf(lastLandings));
            view.putInt("Drops", drops);
            view.store("LastDrops", GulletDrop.CODEC.listOf(), List.copyOf(lastDrops));
            view.putBoolean("HasOutlet", hasOutlet);
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        loading = true;
        inventory.read(view);
        loading = false;
        for (int slot = 0; slot < filled.length; slot++)
            filled[slot] = !inventory.getItem(slot).isEmpty();
        readSettings(view);
        active = view.getBooleanOr("Active", false);
        status = read(view, "Status", status);
        lastReceiver = view.read("LastReceiver", GlobalPos.CODEC).orElse(null);
        if (clientPacket) {
            receivers = view.getIntOr("Receivers", 0);
            unsent = view.getStringOr("Unsent", "");
            sent = view.getIntOr("Sent", 0);
            received = view.getIntOr("Received", 0);
            landings = view.getIntOr("Landings", 0);
            lastLandings.clear();
            view.read("LastLandings", GulletLanding.CODEC.listOf()).ifPresent(lastLandings::addAll);
            drops = view.getIntOr("Drops", 0);
            lastDrops.clear();
            view.read("LastDrops", GulletDrop.CODEC.listOf()).ifPresent(lastDrops::addAll);
            hasOutlet = view.getBooleanOr("HasOutlet", false);
        }
        // last: the client's behaviours look at what was just read
        super.read(view, clientPacket);
    }
}
