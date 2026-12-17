package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.equipment.clipboard.ClipboardCloneable;
import com.zurrtum.create.content.fluids.transfer.GenericItemEmptying;
import com.zurrtum.create.content.logistics.filter.FilterItemStack;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import io.github.soryyyn.elsewhere.gullet.GulletFrequencyBehaviour;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Siphon, kept by the block with its exit. A bucket of Gloam opens it for good; a redstone signal closes it. A
 * sender passes the liquid pumped into its entry on to the receivers with the same two items, in any dimension
 * ({@link SiphonDirectory}). A receiver pours what arrives out of its exit, or a pump pulls it out.
 *
 * <p>It never loads chunks: the liquid waits in the sender until a receiver is loaded. It goes from tank to tank in one
 * step on the server thread, so nothing is ever between two Siphons.
 */
public class GloamSiphonBlockEntity extends SmartBlockEntity implements ExtendedMenuProvider<BlockPos>,
    ClipboardCloneable {
    /**
     * What it is doing, for the goggles. The first two mean it is closed. From {@link #NO_RECEIVER} on liquid waits in it:
     * for a sender the last reason that applies to any of its receivers is shown.
     */
    public enum Status {
        NO_GLOAM, POWERED, UNSET, NO_FILTER, IDLE, FLOWING, NO_RECEIVER, NOT_WANTED, NOT_LOADED, OTHER_LIQUID, FULL,
        NO_OUTLET, OUTLET_FULL;

        public boolean isOpen() {
            return ordinal() >= UNSET.ordinal();
        }

        /** Open, and it has the items it is linked by and a filter. */
        public boolean works() {
            return ordinal() >= IDLE.ordinal();
        }
    }

    static final String CLIPBOARD_KEY = "GloamSiphon";
    private static final int SYNC_TICKS = 5;
    /** How long it still counts as flowing after liquid moved: a slow pump moves some only now and then. */
    private static final int FLOWING_TICKS = 10;

    private final SiphonTank tank = new SiphonTank(this);
    private GulletFrequencyBehaviour frequency;
    private GulletDirection direction = GulletDirection.SEND;
    private GulletSplit split = GulletSplit.ROUND_ROBIN;
    /** An item with the one liquid that goes in. What is in already comes out, whatever the filter says. */
    private FilterItemStack filter = FilterItemStack.empty();
    private boolean active;

    private Status status = Status.NO_GLOAM;
    /** Why the liquid waits, as of the last try. */
    private Status waits = Status.IDLE;
    private int untilTry, sinceFlow = FLOWING_TICKS, lastAmount;
    /** How many loaded Siphons it can send to: counted on the server, synced for the goggles. */
    private int receivers;
    private @Nullable GlobalPos lastReceiver;
    private boolean powered, syncPending;
    /** For a receiver: how many senders asked for room in this tick and in the one before, and the room there was. */
    private int askedTick, askedNow, askedBefore, room;

    /** The liquid that went through it last, also while the tank is empty. */
    private FluidStack passing = FluidStack.EMPTY;
    /** How many blocks of air it pours through. */
    private int gap;
    /** On the client: how much of the flow is shown, from 0 to 1. */
    private float flow, flowBefore;

    public GloamSiphonBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_SIPHON, pos, state);
        setLazyTickRate(5);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(frequency = new GulletFrequencyBehaviour(this, this::settingsChanged));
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

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            flowBefore = flow;
            flow += ((status == Status.FLOWING ? 1 : 0) - flow) * 0.25f;
            return;
        }
        updateOpen();
        if (status.works())
            work(server);
        if (syncPending && server.getGameTime() % SYNC_TICKS == 0) {
            syncPending = false;
            sendData();
        }
    }

    private void work(ServerLevel server) {
        // a pump moved some
        if (tank.amount() != lastAmount)
            flows(tank.getFluid());
        if (tank.isEmpty())
            waits = Status.IDLE;
        else if (--untilTry <= 0) {
            waits = direction.sends() ? send(server) : pour();
            // a full receiver shares its room among those that ask in the same tick
            untilTry = waits == Status.IDLE || waits == Status.FULL ? 0 : ElsewhereConfig.SIPHON_RETRY_TICKS;
        }
        lastAmount = tank.amount();
        sinceFlow++;
        setStatus(sinceFlow < FLOWING_TICKS ? Status.FLOWING : waits);
    }

    /** Passes liquid on to the receivers in the order of the split. Returns why it waits if nobody took any. */
    private Status send(ServerLevel server) {
        SiphonDirectory directory = SiphonDirectory.get(server.getServer());
        GlobalPos here = globalPos();
        int left = Math.min(tank.amount(), ElsewhereConfig.SIPHON_MB_PER_TICK * GloamTank.MB);
        boolean sent = false;
        Status why = Status.NO_RECEIVER;
        for (GlobalPos pos : split.order(directory.receivers(channel()), here, lastReceiver, new Random())) {
            if (left <= 0)
                break;
            if (!GulletDirectory.isLoaded(server.getServer(), pos)) {
                why = worse(why, Status.NOT_LOADED);
                continue;
            }
            if (!(server.getServer().getLevel(pos.dimension()).getBlockEntity(pos.pos())
                instanceof GloamSiphonBlockEntity receiver)) {
                directory.remove(pos);
                continue;
            }
            if (!receiver.allows(tank.getFluid())) {
                why = worse(why, Status.NOT_WANTED);
                continue;
            }
            int went = receiver.receive(tank.getFluid(), left, channel());
            if (went == 0) {
                why = worse(why, receiver.tank.holdsOther(tank.getFluid()) ? Status.OTHER_LIQUID : Status.FULL);
                continue;
            }
            flows(tank.getFluid());
            tank.drain(went);
            left -= went;
            if (!sent)
                lastReceiver = pos;
            sent = true;
        }
        return sent ? Status.IDLE : why;
    }

    private static Status worse(Status a, Status b) {
        return a.compareTo(b) > 0 ? a : b;
    }

    /** Whether the Siphon at {@code pos} could get what this one holds or, while it is empty, the liquid of its filter. */
    private boolean reaches(ServerLevel server, GlobalPos pos) {
        if (!GulletDirectory.isLoaded(server.getServer(), pos) || !(server.getServer().getLevel(pos.dimension()).getBlockEntity(pos.pos())
            instanceof GloamSiphonBlockEntity receiver))
            return false;
        return receiver.allows(tank.isEmpty() ? filter.fluid(level) : tank.getFluid());
    }

    /** Takes what fits of a liquid sent on {@code channel}; returns how much that was. */
    private int receive(FluidStack liquid, int most, GulletChannel channel) {
        if (!receives() || !channel.equals(channel()) || tank.holdsOther(liquid))
            return 0;
        int went = tank.fill(liquid, Math.min(most, share()));
        if (went > 0)
            flows(liquid);
        return went;
    }

    /** An even part of its room for each sender that asks, so that the first one doesn't take it all every tick. */
    private int share() {
        int now = level.getServer().getTickCount();
        if (now != askedTick) {
            askedBefore = now == askedTick + 1 ? askedNow : 0;
            askedNow = 0;
            askedTick = now;
            room = tank.getMaxAmountPerStack() - tank.amount();
        }
        askedNow++;
        return Mth.positiveCeilDiv(room, Math.max(askedBefore, askedNow));
    }

    /** Pours out of the exit, if something there takes it. */
    private Status pour() {
        SiphonOutlet outlet = SiphonOutlet.of(level, worldPosition, facing());
        int now = outlet == null ? 0 : outlet.gap();
        syncPending |= now != gap;
        gap = now;
        if (outlet == null)
            return Status.NO_OUTLET;
        int went = outlet.pour(tank.portion(tank.amount()));
        if (went == 0)
            return Status.OUTLET_FULL;
        flows(tank.getFluid());
        tank.drain(went);
        return Status.IDLE;
    }

    private void flows(FluidStack liquid) {
        sinceFlow = 0;
        if (liquid.isEmpty() || tank.matches(liquid, passing))
            return;
        passing = liquid.copyWithAmount(1);
        syncPending = true;
    }

    private void updateOpen() {
        if (!active)
            setStatus(Status.NO_GLOAM);
        else if (powered)
            setStatus(Status.POWERED);
        else if (channel().isEmpty())
            setStatus(Status.UNSET);
        else if (filter.isEmpty())
            setStatus(Status.NO_FILTER);
        else if (!status.works())
            setStatus(Status.IDLE);
    }

    private void setStatus(Status status) {
        if (this.status == status)
            return;
        Status before = this.status;
        this.status = status;
        setChanged();
        syncPending = true;
        if (before.isOpen() != status.isOpen())
            showOpen(status.isOpen());
        if (before.works() != status.works())
            updateDirectory();
    }

    /** Opens or closes both blocks. */
    private void showOpen(boolean open) {
        BlockPos entry = SiphonPartBlock.other(worldPosition, getBlockState());
        if (SiphonPartBlock.hasOther(level, worldPosition, getBlockState()))
            level.setBlock(entry, level.getBlockState(entry).setValue(SiphonPartBlock.OPEN, open), Block.UPDATE_CLIENTS);
        level.setBlock(worldPosition, getBlockState().setValue(SiphonPartBlock.OPEN, open), Block.UPDATE_CLIENTS);
        level.playSound(null, worldPosition,
            open ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS,
            0.7f, 0.8f);
    }

    private boolean hasSignal() {
        return level.hasNeighborSignal(worldPosition)
            || level.hasNeighborSignal(SiphonPartBlock.other(worldPosition, getBlockState()));
    }

    /** Swaps the two blocks, so that what was the entry is the exit. Settings and liquid stay. */
    void turnRound(ServerLevel server) {
        Direction facing = facing().getOpposite();
        BlockPos exit = SiphonPartBlock.other(worldPosition, getBlockState());
        boolean open = getBlockState().getValue(SiphonPartBlock.OPEN);
        CompoundTag saved = saveCustomOnly(server.registryAccess());
        // neighbours are told once both are there: each alone would break the other
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
        server.setBlock(worldPosition, SiphonPartBlock.entry(facing).setValue(SiphonPartBlock.OPEN, open), flags);
        server.setBlock(exit, SiphonPartBlock.exit(facing).setValue(SiphonPartBlock.OPEN, open), flags);
        if (server.getBlockEntity(exit) instanceof GloamSiphonBlockEntity turned) {
            turned.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved));
            turned.powered = powered;
            turned.settingsChanged();
        }
        for (BlockPos pos : List.of(worldPosition, exit))
            server.updateNeighborsAt(pos, server.getBlockState(pos).getBlock());
    }

    public GlobalPos globalPos() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public Direction facing() {
        return getBlockState().getValue(SiphonPartBlock.FACING);
    }

    public SiphonTank tank() {
        return tank;
    }

    /** The tank as pipes find it: only where the exit is. */
    public @Nullable SiphonTank tank(@Nullable Direction side) {
        return side == facing() ? tank : null;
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

    /** It sends or receives, never both, and nothing about it is random: other modes leave it as it is. */
    public void setMode(GulletDirection direction, GulletSplit split) {
        if (direction != GulletDirection.BOTH)
            this.direction = direction;
        if (split != GulletSplit.RANDOM)
            this.split = split;
        settingsChanged();
    }

    public ItemStack filter() {
        return filter.item();
    }

    /** Only something that holds a liquid can be the filter, not Create's filter items: a Siphon is for one liquid. */
    public boolean setFilter(ItemStack stack) {
        if (!stack.isEmpty() && !GenericItemEmptying.canItemBeEmptied(level, stack))
            return false;
        filter = FilterItemStack.of(stack.copyWithCount(1));
        settingsChanged();
        return true;
    }

    boolean allows(FluidStack liquid) {
        return !filter.isEmpty() && filter.test(level, liquid);
    }

    /** What a bucket of Gloam does: from now on it opens. */
    public void activate() {
        active = true;
        settingsChanged();
    }

    /** Whether a bucket of Gloam has opened it, even if redstone closes it now. */
    public boolean hasGloam() {
        return active;
    }

    public Status status() {
        return status;
    }

    boolean sends() {
        return !isRemoved() && status.works() && direction.sends();
    }

    public boolean receives() {
        return !isRemoved() && status.works() && direction.receives();
    }

    public int receivers() {
        return receivers;
    }

    /** The liquid that went through it last. */
    public FluidStack passing() {
        return passing;
    }

    /** How many blocks of air it pours through. */
    public int gap() {
        return gap;
    }

    public float flow(float partialTick) {
        return Mth.lerp(partialTick, flowBefore, flow);
    }

    /** A click with something in hand: Gloam opens a closed Siphon, anything else its screen. */
    InteractionResult useItem(Player player, InteractionHand hand, ItemStack held) {
        if (held.is(AllItems.WRENCH))
            return InteractionResult.PASS;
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
        return new SiphonMenu(id, playerInventory, this);
    }

    @Override
    public String getClipboardKey() {
        return CLIPBOARD_KEY;
    }

    /** With the link: a clipboard used on the entry gets it only from here. */
    @Override
    public boolean writeToClipboard(ValueOutput view, Direction side) {
        writeSettings(view);
        view.store("Link", GulletChannel.CODEC, channel());
        return true;
    }

    @Override
    public boolean readFromClipboard(ValueInput view, Player player, Direction side, boolean simulate) {
        if (simulate)
            return true;
        readSettings(view);
        view.read("Link", GulletChannel.CODEC).ifPresent(link -> {
            frequency.setFrequency(true, link.first().getStack());
            frequency.setFrequency(false, link.last().getStack());
        });
        settingsChanged();
        return true;
    }

    private void writeSettings(ValueOutput view) {
        view.putBoolean("Receives", direction.receives());
        view.putBoolean("NearestFirst", split == GulletSplit.NEAREST);
        view.store("Filter", FilterItemStack.CODEC, filter);
    }

    private void readSettings(ValueInput view) {
        direction = view.getBooleanOr("Receives", false) ? GulletDirection.RECEIVE : GulletDirection.SEND;
        split = view.getBooleanOr("NearestFirst", false) ? GulletSplit.NEAREST : GulletSplit.ROUND_ROBIN;
        filter = view.read("Filter", FilterItemStack.CODEC).orElseGet(FilterItemStack::empty);
    }

    void contentsChanged() {
        setChanged();
        syncPending = true;
    }

    private void settingsChanged() {
        if (level == null || level.isClientSide())
            return;
        untilTry = 0;
        updateOpen();
        updateDirectory();
        notifyUpdate();
    }

    private void updateDirectory() {
        if (!(level instanceof ServerLevel server) || isRemoved())
            return;
        SiphonDirectory directory = SiphonDirectory.get(server.getServer());
        directory.update(new SiphonDirectory.Entry(globalPos(), channel(), receives()));
        int now = sends() ? (int) directory.receivers(channel()).stream().filter(pos -> reaches(server, pos)).count() : 0;
        if (now != receivers) {
            receivers = now;
            syncPending = true;
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server)
            SiphonDirectory.get(server.getServer()).remove(globalPos());
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        Direction facing = facing();
        return new AABB(worldPosition).minmax(new AABB(worldPosition.relative(facing.getOpposite())))
            .minmax(new AABB(worldPosition.relative(facing, ElsewhereConfig.SIPHON_POUR_BLOCKS)));
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        writeSettings(view);
        view.putBoolean("Active", active);
        tank.write(view.child("Tank"));
        view.putInt("Status", status.ordinal());
        if (lastReceiver != null)
            view.store("LastReceiver", GlobalPos.CODEC, lastReceiver);
        if (clientPacket) {
            view.putInt("Receivers", receivers);
            view.putInt("Gap", gap);
            if (!passing.isEmpty())
                view.store("Passing", FluidStack.CODEC, passing);
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        readSettings(view);
        active = view.getBooleanOr("Active", false);
        tank.read(view.childOrEmpty("Tank"));
        lastAmount = tank.amount();
        status = Status.values()[Math.clamp(view.getIntOr("Status", 0), 0, Status.values().length - 1)];
        lastReceiver = view.read("LastReceiver", GlobalPos.CODEC).orElse(null);
        if (clientPacket) {
            receivers = view.getIntOr("Receivers", 0);
            gap = view.getIntOr("Gap", 0);
            passing = view.read("Passing", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        }
        super.read(view, clientPacket);
    }
}
