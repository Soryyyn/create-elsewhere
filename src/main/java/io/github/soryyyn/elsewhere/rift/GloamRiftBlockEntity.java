package io.github.soryyyn.elsewhere.rift;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Rift, kept by the front block of its nine. While it is open it burns
 * {@link ElsewhereConfig#RIFT_UPKEEP_MB} of Gloam a second and, if it sends, passes one waiting package every 2 seconds on
 * to a Rift on its channel, in any dimension ({@link RiftDirectory}). A redstone signal, an empty tank or two empty
 * frequency slots close it.
 *
 * <p>A send loads the receiver's chunk for a few seconds; the stack only leaves once the receiver is there and takes
 * it, all on the server thread, so nothing is ever between two Rifts.
 */
public class GloamRiftBlockEntity extends SmartBlockEntity {
    /** What it is doing, for the goggles. The first three mean it is closed. */
    public enum Status {
        NO_CHANNEL, POWERED, NO_GLOAM, IDLE, SENDING, NO_RECEIVER, FULL, WAKING;

        public boolean isOpen() {
            return ordinal() >= IDLE.ordinal();
        }
    }

    /** Keeps the receiving Rift's chunk running for a few seconds after each send, also in an empty dimension. */
    public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
        CreateElsewhere.asResource("rift"), new TicketType(ElsewhereConfig.RIFT_WAKE_TICKS, TicketType.FLAG_LOADING
            | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    private static final int SECOND = 20;
    private static final int SYNC_TICKS = 5;

    public final RiftInventory inventory = new RiftInventory(() -> direction().sends(), this::contentsChanged);
    private final GloamTank gloam = new GloamTank(ElsewhereConfig.RIFT_TANK_MB * GloamTank.MB, this::contentsChanged);
    private RiftFrequencyBehaviour frequency;
    private RiftModeBehaviour mode;

    private Status status = Status.NO_CHANNEL;
    /** How many other Rifts on the channel receive: counted on the server, synced for the goggles. */
    private int receivers;
    private @Nullable GlobalPos lastReceiver;
    private @Nullable GlobalPos waking;
    private int wakingTicks;
    private int sinceUpkeep, sinceSend;
    private long nextFullTry;
    private boolean powered, syncPending, loading;

    /** The last stack that went in or came out, and how many did: the client plays each one when the count goes up. */
    private ItemStack passing = ItemStack.EMPTY;
    private boolean passingIn;
    private int passes;
    private @Nullable RiftLanding landing;
    private int landings;

    public GloamRiftBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_RIFT, pos, state);
        setLazyTickRate(5);
    }

    public static void register() {
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(frequency = new RiftFrequencyBehaviour(this, this::settingsChanged));
        mode = new RiftModeBehaviour(this);
        mode.withCallback(value -> settingsChanged());
        behaviours.add(mode);
        behaviours.add(new DirectBeltInputBehaviour(this).setInsertionHandler((item, side, simulate) ->
            insert(worldPosition, item.stack, side, simulate)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;
        updateOpen();
        if (status.isOpen()) {
            if (++sinceUpkeep >= SECOND) {
                sinceUpkeep = 0;
                gloam.drain(ElsewhereConfig.RIFT_UPKEEP_MB);
            }
            if (++sinceSend >= ElsewhereConfig.RIFT_SEND_TICKS)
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
        updateDirectory();
    }

    private void updateOpen() {
        Status closed = channel().isEmpty() ? Status.NO_CHANNEL : powered ? Status.POWERED
            : gloam.millibuckets() < ElsewhereConfig.RIFT_UPKEEP_MB ? Status.NO_GLOAM : null;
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
        for (RiftPart part : RiftPart.values()) {
            BlockState state = level.getBlockState(part.from(center));
            if (state.is(ElsewhereBlocks.GLOAM_RIFT_EDGE) || part.from(center).equals(worldPosition))
                level.setBlock(part.from(center), state.setValue(GloamRiftBlock.OPEN, open), Block.UPDATE_CLIENTS);
        }
        level.playSound(null, center, open ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
            SoundSource.BLOCKS, 0.7f, 0.6f);
    }

    private boolean hasSignal() {
        BlockPos center = center();
        for (RiftPart part : RiftPart.values())
            if (level.hasNeighborSignal(part.from(center)))
                return true;
        return false;
    }

    /**
     * Sends the next waiting stack to the first Rift, in the order of the mode, that takes any of it. One that isn't
     * loaded is woken and waited for. One that was full when it unloaded still is: it can only empty while it is
     * loaded, so it is woken now and then to do that.
     */
    private void send(ServerLevel server) {
        int slot = direction().sends() ? inventory.nextWaiting() : -1;
        if (slot < 0) {
            waking = null;
            setStatus(Status.IDLE);
            return;
        }
        GlobalPos here = globalPos();
        RiftDirectory directory = RiftDirectory.get(server.getServer());
        List<RiftDirectory.Entry> entries = directory.receivers(channel(), here);
        if (entries.isEmpty()) {
            blocked(Status.NO_RECEIVER);
            return;
        }
        ItemStack stack = inventory.getItem(slot);
        List<GlobalPos> order = mode.split().order(entries.stream().map(RiftDirectory.Entry::pos).toList(), here,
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
                    nextFullTry = server.getGameTime() + ElsewhereConfig.RIFT_RETRY_FULL_TICKS;
                }
                if (!wake(there, pos))
                    continue;
                setStatus(Status.WAKING);
                return;
            }
            wakingDone(pos);
            if (!(there.getBlockEntity(pos.pos()) instanceof GloamRiftBlockEntity receiver)) {
                directory.remove(pos);
                continue;
            }
            ItemStack left = receiver.receive(stack, channel());
            if (left.getCount() == stack.getCount())
                continue;
            there.getChunkSource().addTicketWithRadius(TICKET, ChunkPos.containing(pos.pos()), 2);
            pass(stack, true);
            inventory.setItem(slot, left);
            lastReceiver = pos;
            sinceSend = 0;
            setStatus(Status.SENDING);
            return;
        }
        blocked(Status.FULL);
    }

    /**
     * Takes in a package that falls into the open pool. Weighted Ejectors need this: a package they throw looks for its
     * target in a random direction and mostly lands as an entity instead.
     */
    void swallow(PackageEntity box) {
        boolean onRim = box.getY() >= center().getY() + GloamRiftShapes.RIM_HEIGHT / 16 && box.onGround();
        if (box.isRemoved() || onRim || !status.isOpen() || inventory.insertExist(box.box) == 0)
            return;
        land(new RiftLanding(box.getId(), box.box.copy(), box.position().subtract(Vec3.atLowerCornerOf(center())),
            box.getDeltaMovement(), box.getYRot()));
        box.discard();
    }

    /** What belts and ejectors put in at {@code block}. From above it falls into the pool there. */
    ItemStack insert(BlockPos block, ItemStack stack, Direction side, boolean simulate) {
        int count = simulate ? inventory.countSpace(stack, stack.getCount()) : inventory.insertExist(stack);
        if (count > 0 && !simulate && side == Direction.UP)
            land(new RiftLanding(-1, stack.copyWithCount(1), Vec3.atLowerCornerOf(block.subtract(center()))
                .add(0.5, 1, 0.5), new Vec3(0, -0.3, 0), 0));
        return stack.copyWithCount(stack.getCount() - count);
    }

    /** Sent at once and not with the next sync: the entity's removal is, and nothing would be there in between. */
    private void land(RiftLanding landing) {
        this.landing = landing;
        landings++;
        if (!(level instanceof ServerLevel server))
            return;
        level.playSound(null, center(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.5f, 0.5f);
        for (ServerPlayer player : PlayerLookup.tracking(server, worldPosition))
            player.connection.send(getUpdatePacket());
    }

    private void blocked(Status status) {
        setStatus(status);
        sinceSend -= ElsewhereConfig.RIFT_RETRY_TICKS;
    }

    /** {@code Level.isLoaded} is true before the chunk is there, and then looking into it makes the server wait. */
    private static boolean isReady(ServerLevel level, GlobalPos pos) {
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.pos().getX()),
            SectionPos.blockToSectionCoord(pos.pos().getZ())) != null;
    }

    /** Loads the Rift at {@code pos}; false once it took too long, so the next one gets its turn. */
    private boolean wake(ServerLevel there, GlobalPos pos) {
        if (!pos.equals(waking)) {
            waking = pos;
            wakingTicks = 0;
        }
        there.getChunkSource().addTicketWithRadius(TICKET, ChunkPos.containing(pos.pos()), 2);
        return ++wakingTicks < ElsewhereConfig.RIFT_WAKE_TICKS;
    }

    private void wakingDone(GlobalPos pos) {
        if (pos.equals(waking))
            waking = null;
    }

    /** Takes what fits of a stack sent on {@code channel}; returns the rest, all of it while this Rift is closed. */
    private ItemStack receive(ItemStack stack, RiftChannel channel) {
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
        syncPending = true;
        if (level != null)
            level.playSound(null, center(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.15f, in ? 0.5f : 0.7f);
    }

    public GlobalPos globalPos() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public BlockPos center() {
        return GloamRiftBlock.center(worldPosition, getBlockState());
    }

    public RiftChannel channel() {
        return frequency.channel();
    }

    public RiftFrequencyBehaviour frequency() {
        return frequency;
    }

    public RiftModeBehaviour mode() {
        return mode;
    }

    public RiftDirection direction() {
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
    public @Nullable RiftLanding landing() {
        return landing;
    }

    public int landings() {
        return landings;
    }

    /** Gives the player everything that arrived. */
    public InteractionResult takeArrived(Player player) {
        if (player.isSpectator() || inventory.count(false) == 0)
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            for (int slot = RiftInventory.ARRIVED; slot < RiftInventory.SIZE; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty())
                    continue;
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
        RiftDirectory directory = RiftDirectory.get(server.getServer());
        directory.update(new RiftDirectory.Entry(globalPos(), channel(), receives(), inventory.isFull()));
        int now = directory.receivers(channel(), globalPos()).size();
        if (now != receivers) {
            receivers = now;
            syncPending = true;
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            RiftDirectory.get(server.getServer()).remove(globalPos());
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
                view.store("Landing", RiftLanding.CODEC, landing);
            view.putBoolean("PassingIn", passingIn);
            if (!passing.isEmpty())
                view.store("Passing", ItemStack.CODEC, passing);
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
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
            landing = view.read("Landing", RiftLanding.CODEC).orElse(null);
            passingIn = view.getBooleanOr("PassingIn", false);
            passing = view.read("Passing", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        }
    }
}
