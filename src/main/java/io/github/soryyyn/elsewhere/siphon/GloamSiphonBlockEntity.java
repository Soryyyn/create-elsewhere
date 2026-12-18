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
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import io.github.soryyyn.elsewhere.gullet.GulletFrequencyBehaviour;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Siphon. A bucket of Gloam opens it for good; a redstone signal closes it. A sender passes the liquid pumped
 * into its opening on to the receivers with the same two items, in any dimension ({@link SiphonDirectory}). A receiver
 * pours what arrives out of its spout, or a pump pulls it out.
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

    private static final String CLIPBOARD_KEY = "GloamSiphon";
    private static final int SYNC_TICKS = 5;
    /** How long it still counts as flowing after liquid moved: a slow pump moves some only now and then. */
    private static final int FLOWING_TICKS = 10;
    /** How full it looks at least while liquid flows through it, which seldom leaves any in it. */
    private static final float FLOWING_LEVEL = 0.6f;

    private final SiphonTank tank = new SiphonTank(this);
    private GulletFrequencyBehaviour frequency;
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
    /** On the client: how much of the flow is shown and how full it looks, from 0 to 1. */
    private float flow, flowBefore, filled, filledBefore;

    public GloamSiphonBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_SIPHON, pos, state);
        setLazyTickRate(5);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(frequency = new GulletFrequencyBehaviour(this, this::settingsChanged));
        behaviours.add(new SiphonFilterBehaviour(this));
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
            filledBefore = filled;
            boolean flows = status == Status.FLOWING;
            flow += ((flows ? 1 : 0) - flow) * 0.25f;
            float full = tank.amount() / (float) tank.getMaxAmountPerStack();
            filled += (Math.max(full, flows ? FLOWING_LEVEL : 0) - filled) * 0.2f;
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
            waits = isReceiver() ? pour() : send(server);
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

    /** Pours out of the spout, if something there takes it. */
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

    private void showOpen(boolean open) {
        level.setBlock(worldPosition, getBlockState().setValue(GloamSiphonBlock.OPEN, open), Block.UPDATE_CLIENTS);
        if (open)
            level.playSound(null, worldPosition, ElsewhereSounds.GLOAM_SIPHON_OPEN, SoundSource.BLOCKS, 1, 1.3f);
        else
            level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 0.7f,
                0.8f);
    }

    private boolean hasSignal() {
        return level.hasNeighborSignal(worldPosition);
    }

    public GlobalPos globalPos() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    /** Where its mouth is. */
    public Direction facing() {
        return getBlockState().getValue(GloamSiphonBlock.FACING);
    }

    /** Whether it has a spout, also while it doesn't work. Otherwise it is a sender. */
    public boolean isReceiver() {
        return getBlockState().getValue(GloamSiphonBlock.RECEIVES);
    }

    /** Makes it a receiver or a sender. Settings and liquid stay. */
    public void setReceiver(boolean receiver) {
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(GloamSiphonBlock.RECEIVES, receiver));
        settingsChanged();
    }

    public SiphonTank tank() {
        return tank;
    }

    /** The tank as pipes find it: only where its mouth is. */
    public @Nullable SiphonTank tank(@Nullable Direction side) {
        return side == facing() ? tank : null;
    }

    public GulletChannel channel() {
        return frequency.channel();
    }

    public GulletFrequencyBehaviour frequency() {
        return frequency;
    }

    public GulletSplit split() {
        return split;
    }

    /** Nothing about it is random: that leaves it as it is. */
    public void setSplit(GulletSplit split) {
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
        resolveFilter();
        settingsChanged();
        return true;
    }

    /**
     * Has the filter look up its liquid now. It does that once, when first asked, in a transaction of its own for some
     * items: if a pump asks first, which is in one already, the game crashes.
     */
    private void resolveFilter() {
        if (level instanceof ServerLevel)
            filter.fluid(level);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        resolveFilter();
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

    public boolean sends() {
        return !isRemoved() && status.works() && !isReceiver();
    }

    public boolean receives() {
        return !isRemoved() && status.works() && isReceiver();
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

    /** How full it looks, from 0 to 1. */
    public float filled(float partialTick) {
        return Mth.lerp(partialTick, filledBefore, filled);
    }

    /**
     * A click with something in hand: another Siphon gets its settings, to be its other end. Gloam opens a closed Siphon,
     * anything else its screen.
     */
    InteractionResult useItem(Player player, InteractionHand hand, ItemStack held) {
        if (held.is(AllItems.WRENCH))
            return InteractionResult.PASS;
        if (held.is(ElsewhereItems.GLOAM_SIPHON) && !(channel().isEmpty() && filter.isEmpty())) {
            held.set(ElsewhereDataComponents.SIPHON_SETTINGS, settings(!isReceiver()));
            level.playSound(player, worldPosition, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.8f, 0.8f);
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
        return new SiphonMenu(id, playerInventory, this);
    }

    @Override
    public String getClipboardKey() {
        return CLIPBOARD_KEY;
    }

    private SiphonSettings settings(boolean forReceiver) {
        Optional<ItemStackTemplate> liquid = filter.isEmpty() ? Optional.empty()
            : Optional.of(ItemStackTemplate.fromNonEmptyStack(filter.item()));
        return new SiphonSettings(channel(), liquid, split == GulletSplit.NEAREST, forReceiver);
    }

    /** Takes over everything but whether it receives. */
    void apply(SiphonSettings settings) {
        frequency.setFrequency(true, settings.link().first().getStack());
        frequency.setFrequency(false, settings.link().last().getStack());
        split = settings.split();
        setFilter(settings.filterItem());
    }

    /** Reading the settings here also keeps the block from storing the item's: a copy of it would get them back. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        SiphonSettings copied = components.get(ElsewhereDataComponents.SIPHON_SETTINGS);
        if (copied != null && level != null && !level.isClientSide())
            apply(copied);
    }

    @Override
    public boolean writeToClipboard(ValueOutput view, Direction side) {
        view.store("Settings", SiphonSettings.CODEC, settings(isReceiver()));
        return true;
    }

    @Override
    public boolean readFromClipboard(ValueInput view, Player player, Direction side, boolean simulate) {
        Optional<SiphonSettings> copied = view.read("Settings", SiphonSettings.CODEC);
        if (!simulate)
            copied.ifPresent(this::apply);
        return copied.isPresent();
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
        return new AABB(worldPosition).minmax(
            new AABB(worldPosition.relative(facing(), ElsewhereConfig.SIPHON_POUR_BLOCKS)));
    }

    /** For schematics: the settings, without the Gloam and the liquid. */
    @Override
    public void writeSafe(ValueOutput view) {
        super.writeSafe(view);
        writeSettings(view);
    }

    private void writeSettings(ValueOutput view) {
        view.putBoolean("NearestFirst", split == GulletSplit.NEAREST);
        view.store("Filter", FilterItemStack.CODEC, filter);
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
        split = view.getBooleanOr("NearestFirst", false) ? GulletSplit.NEAREST : GulletSplit.ROUND_ROBIN;
        filter = view.read("Filter", FilterItemStack.CODEC).orElseGet(FilterItemStack::empty);
        resolveFilter();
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
