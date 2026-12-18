package io.github.soryyyn.elsewhere.funnel;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorBlockEntity;
import com.zurrtum.create.content.logistics.funnel.FunnelBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * One end of two linked Gloam Funnels. The one that swallows gathers up to a stack of one item and sends it to the other,
 * which puts it on what is below it. What is still in one after it was turned round comes out of it again.
 */
public class GloamFunnelBlockEntity extends FunnelBlockEntity {
    /** What it does or waits for, for goggles. */
    public enum Status { WORKING, UNLINKED, NOT_LOADED, POWERED, NO_ROOM }

    /** How long it can't put an item down before goggles say so: on a busy belt there are always short waits. */
    private static final int NO_ROOM_TICKS = 20;

    private @Nullable BlockPos partner;
    private boolean receives;
    private ItemStack held = ItemStack.EMPTY;
    private int cooldown, refused;
    private Status status = Status.UNLINKED;

    public GloamFunnelBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    // Create's constructor gives every funnel the type of its own ones

    @Override
    public BlockEntityType<?> getType() {
        return ElsewhereBlockEntityTypes.GLOAM_FUNNEL;
    }

    @Override
    public Holder<BlockEntityType<?>> typeHolder() {
        return getType().builtInRegistryHolder();
    }

    @Override
    public boolean isValidBlockState(BlockState state) {
        return getType().isValid(state);
    }

    /** Called by the constructor of the class above, before this one's fields are set. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new FunnelThroat(this));
        for (BlockEntityBehaviour<?> behaviour : behaviours)
            if (behaviour instanceof ServerFilteringBehaviour filter)
                filter.onlyActiveWhen(() -> !receives);
    }

    /** None to draw, there is Gloam in its place. On the server Create also asks this before it plays the sound. */
    @Override
    public boolean hasFlap() {
        return !level.isClientSide() && super.hasFlap();
    }

    /** Links two that have no partner. The second one does the opposite of the first. */
    public static void link(GloamFunnelBlockEntity first, GloamFunnelBlockEntity second) {
        first.partner = second.worldPosition;
        second.partner = first.worldPosition;
        second.receives = !first.receives;
        GloamFunnelBlockEntity swallows = first.receives ? second : first, spits = first.receives ? first : second;
        if (swallows.filter().getFilter().isEmpty())
            swapFilters(swallows.filter(), spits.filter());
        for (GloamFunnelBlockEntity funnel : List.of(first, second)) {
            funnel.align();
            funnel.updateStatus();
            funnel.notifyUpdate();
        }
    }

    public boolean isLinked() {
        return partner != null;
    }

    public @Nullable BlockPos partnerPos() {
        return partner;
    }

    /** Whether it spits out what the other one swallows. */
    public boolean receives() {
        return receives;
    }

    public Status status() {
        return status;
    }

    /** What it swallowed and has not passed on yet. */
    public ItemStack held() {
        return held;
    }

    /** Swaps the two ends, the filter too. False if the other end is not loaded. */
    boolean turn() {
        GloamFunnelBlockEntity end = partner();
        if (partner != null && end == null)
            return false;
        receives = !receives;
        align();
        if (end != null) {
            end.receives = !receives;
            end.align();
            swapFilters(filter(), end.filter());
            end.notifyUpdate();
        }
        notifyUpdate();
        return true;
    }

    private static void swapFilters(ServerFilteringBehaviour one, ServerFilteringBehaviour other) {
        ItemStack item = one.getFilter().copy();
        int count = one.count;
        boolean upTo = one.upTo;
        one.setFilter(other.getFilter());
        one.count = other.count;
        one.upTo = other.upTo;
        other.setFilter(item);
        other.count = count;
        other.upTo = upTo;
    }

    private ServerFilteringBehaviour filter() {
        return getBehaviour(ServerFilteringBehaviour.TYPE);
    }

    /** The other end, if it is loaded and still linked to this one. */
    private @Nullable GloamFunnelBlockEntity partner() {
        return partner != null && level.isLoaded(partner)
            && level.getBlockEntity(partner) instanceof GloamFunnelBlockEntity end && worldPosition.equals(end.partner)
            ? end : null;
    }

    private boolean powered() {
        return getBlockState().getValue(GloamFunnelBlock.POWERED);
    }

    /** Faces it the way its belt runs now. */
    private void align() {
        BlockState state = getBlockState(), turned = GloamFunnelBlock.turned(state, level, worldPosition, receives);
        if (turned != state)
            level.setBlockAndUpdate(worldPosition, turned);
    }

    /** Takes in what fits of the stack and returns the rest. */
    ItemStack swallow(ItemStack stack, boolean simulate) {
        if (receives || stack.isEmpty() || PackageItem.isPackage(stack) || powered())
            return stack;
        GloamFunnelBlockEntity end = partner();
        if (end == null || end.powered())
            return stack;
        ServerFilteringBehaviour filter = filter();
        int room = stack.getMaxStackSize();
        if (filter.upTo && filter.isCountVisible())
            room = Math.min(room, filter.count);
        if (!held.isEmpty())
            // an exact amount stays one, it isn't added to the last
            room = filter.upTo && ItemStack.isSameItemSameComponents(held, stack) ? room - held.getCount() : 0;
        int taken = Math.min(room, stack.getCount());
        // a Weighted Ejector keeps the whole stack when only a part of it is taken, which would double that part
        if (taken <= 0 || taken < stack.getCount() && level.getBlockEntity(worldPosition.below()) instanceof EjectorBlockEntity)
            return stack;
        if (!simulate) {
            held = stack.copyWithCount(held.getCount() + taken);
            specks();
            setChanged();
        }
        return taken == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - taken);
    }

    /** Puts the stack on what is below and returns what it doesn't take. */
    private ItemStack spitOut(ItemStack stack) {
        DirectBeltInputBehaviour below =
            BlockEntityBehaviour.get(level, worldPosition.below(), DirectBeltInputBehaviour.TYPE);
        Direction facing = getBlockState().getValue(GloamFunnelBlock.HORIZONTAL_FACING);
        if (below == null || !below.canInsertFromSide(facing) || below.isOccupied(facing))
            return stack;
        ItemStack rest = below.handleInsertion(stack.copy(), facing, false);
        int moved = stack.getCount() - rest.getCount();
        if (moved > 0) {
            flap(false);
            onTransfer(stack.copyWithCount(moved));
            specks();
        }
        return rest;
    }

    private void specks() {
        if (level instanceof ServerLevel server)
            server.sendParticles(ElsewhereParticleTypes.GLOAM_BIT, worldPosition.getX() + 0.5, worldPosition.getY() + 0.3,
                worldPosition.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide())
            return;
        align();
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (held.isEmpty() || powered())
            return;
        GloamFunnelBlockEntity end = receives ? this : partner();
        if (end == null || end.powered())
            return;
        ItemStack rest = end.spitOut(held);
        if (rest.getCount() == held.getCount()) {
            refused++;
            return;
        }
        held = rest.copy();
        refused = 0;
        cooldown = ElsewhereConfig.FUNNEL_SEND_TICKS;
        setChanged();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide())
            return;
        if (partner != null && level.isLoaded(partner) && partner() == null) {
            // copied by a command, or the other end went without a word
            partner = null;
            notifyUpdate();
        }
        updateStatus();
    }

    private void updateStatus() {
        GloamFunnelBlockEntity end = partner();
        Status now = partner == null ? Status.UNLINKED
            : end == null ? Status.NOT_LOADED
            : powered() || end.powered() ? Status.POWERED
            : (receives ? end : this).refused > NO_ROOM_TICKS ? Status.NO_ROOM : Status.WORKING;
        if (now == status)
            return;
        status = now;
        sendData();
    }

    @Override
    public void destroy() {
        super.destroy();
        GloamFunnelBlockEntity end = partner();
        if (end != null) {
            end.partner = null;
            end.updateStatus();
            end.notifyUpdate();
        }
        Block.popResource(level, worldPosition, held);
        held = ItemStack.EMPTY;
    }

    @Override
    public void clearContent() {
        super.clearContent();
        held = ItemStack.EMPTY;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putBoolean("Receives", receives);
        view.storeNullable("Partner", BlockPos.CODEC, partner);
        view.store("Held", ItemStack.OPTIONAL_CODEC, held);
        view.putInt("SendCooldown", cooldown);
        if (clientPacket)
            view.putInt("Status", status.ordinal());
    }

    /** For schematics: a printed one has no partner yet. */
    @Override
    public void writeSafe(ValueOutput view) {
        super.writeSafe(view);
        view.putBoolean("Receives", receives);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        receives = view.getBooleanOr("Receives", false);
        partner = view.read("Partner", BlockPos.CODEC).orElse(null);
        held = view.read("Held", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        cooldown = view.getIntOr("SendCooldown", 0);
        if (clientPacket)
            status = Status.values()[view.getIntOr("Status", 0)];
    }
}
