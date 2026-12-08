package io.github.soryyyn.sticky.belt;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.BeltInventory;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.foundation.utility.BlockHelper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The underside of a Sticky Belt (the back of an upright one): items stuck there ride the other way, so one belt is a
 * two-way street. At the end of its run an item goes into the block there if that takes items, lands on the block
 * beside the top of an upright belt, or, with nothing there, wraps round the pulley onto the top; nothing falls off a
 * sticky belt. A Scraper under the belt or a Mechanical Arm takes items off. Only the belt's controller has one; it
 * moves its items on both sides, the server decides where they go.
 */
public final class StickyUnderside {
    /** Like on top: one item per block at most. */
    public static final float SPACING = 1;

    private final BeltBlockEntity belt;
    private final List<TransportedItemStack> items = new ArrayList<>();

    public StickyUnderside(BeltBlockEntity belt) {
        this.belt = belt;
    }

    public List<TransportedItemStack> items() {
        return items;
    }

    /** How far items underneath move each tick: against the top, in belt positions (they grow from the controller). */
    public float speed() {
        return -belt.getDirectionAwareBeltMovementSpeed();
    }

    public void tick() {
        if (items.isEmpty())
            return;
        float speed = speed();
        Level level = belt.getLevel();
        if (level == null)
            return;
        boolean server = !level.isClientSide() || belt.isVirtual();
        boolean positive = speed > 0;
        // the one furthest along first, so each one knows the one in front of it
        items.sort(Comparator.comparingDouble(item -> positive ? -item.beltPosition : item.beltPosition));
        TransportedItemStack front = null;
        boolean changed = false;
        for (Iterator<TransportedItemStack> it = items.iterator(); it.hasNext(); ) {
            TransportedItemStack item = it.next();
            item.prevBeltPosition = item.beltPosition;
            item.prevSideOffset = item.sideOffset;
            if (item.stack.isEmpty()) {
                it.remove();
                changed = true;
                continue;
            }
            if (speed == 0) {
                front = item;
                continue;
            }
            if (item.lockedExternally) {
                // an arm is about to take it: it waits
                item.lockedExternally = false;
                front = item;
                continue;
            }
            float movement = speed;
            if (front != null) {
                float gap = front.beltPosition - item.beltPosition;
                movement = positive ? Math.clamp(gap - SPACING, 0, movement) : Math.clamp(gap + SPACING, movement, 0);
            }
            float end = positive ? belt.beltLength : 0;
            float next = item.beltPosition + movement;
            boolean atEnd = positive ? next >= end : next <= end;
            item.beltPosition = atEnd ? end : next;
            item.sideOffset *= 0.8f;
            if (atEnd && server && leave(item, positive)) {
                it.remove();
                changed = true;
                continue;
            }
            front = item;
        }
        if (changed)
            belt.notifyUpdate();
    }

    /** Where an item at the end of its run goes; true when it left. */
    private boolean leave(TransportedItemStack item, boolean positive) {
        BlockPos beyond = BeltHelper.getPositionForOffset(belt, positive ? belt.beltLength : -1);
        if (!StickyBelt.isStickyVertical(belt)) {
            Direction travel = belt.getMovementFacing().getOpposite();
            Boolean inserted = insert(item, beyond, travel);
            if (inserted != null)
                return inserted;
            return !solidSide(beyond, travel) && wrap(item, positive);
        }
        Direction forward = StickyBelt.forward(belt.getBlockState());
        Direction travel = positive ? forward : forward.getOpposite();
        if (travel == Direction.DOWN) {
            Boolean inserted = insert(item, beyond, Direction.DOWN);
            if (inserted != null)
                return inserted;
            return !solidSide(beyond, Direction.DOWN) && wrap(item, positive);
        }
        // up and over the top, towards the face it doesn't ride
        Direction over = StickyBelt.laneFace(belt.getBlockState(), true).getOpposite();
        BlockPos top = StickyBelt.top(belt);
        BlockPos target = top.relative(over);
        Boolean inserted = insert(item, target, over);
        if (inserted != null)
            return inserted;
        if (!solid(target))
            return wrap(item, positive);
        if (solid(top.above()) || solid(target.above()))
            return false;
        throwOverTop(belt.getLevel(), top, over, item.stack);
        return true;
    }

    /**
     * Into the block at {@code target} moving {@code side}: null when it takes no items, true when it took all, false
     * when it took some or none (the item waits).
     */
    @Nullable
    private Boolean insert(TransportedItemStack item, BlockPos target, Direction side) {
        DirectBeltInputBehaviour input = BlockEntityBehaviour.get(belt.getLevel(), target, DirectBeltInputBehaviour.TYPE);
        if (input == null)
            return null;
        if (!input.canInsertFromSide(side))
            return false;
        ItemStack remainder = input.handleInsertion(item, side, false);
        if (remainder.isEmpty())
            return true;
        if (!ItemStack.matches(remainder, item.stack)) {
            item.stack = remainder;
            belt.notifyUpdate();
        }
        return false;
    }

    /** Like Create's belt end: a block whose face towards the item is solid holds it back, others it passes. */
    private boolean solidSide(BlockPos pos, Direction travel) {
        Level level = belt.getLevel();
        return BlockHelper.hasBlockSolidSide(level.getBlockState(pos), level, pos, travel.getOpposite());
    }

    private boolean solid(BlockPos pos) {
        Level level = belt.getLevel();
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** Round the pulley onto the top, which runs back the other way; false (it waits) if the top is full there. */
    private boolean wrap(TransportedItemStack item, boolean positive) {
        BeltInventory top = belt.getInventory();
        if (top == null)
            return false;
        float edge = positive ? belt.beltLength : 0;
        for (TransportedItemStack other : top.getTransportedItems())
            if (Math.abs(other.beltPosition - edge) < SPACING)
                return false;
        item.beltPosition = item.prevBeltPosition = edge;
        item.insertedAt = positive ? belt.beltLength - 1 : 0;
        item.insertedFrom = Direction.DOWN;
        top.addItem(item);
        return true;
    }

    /** An item going over the top of an upright belt, in a little arc onto the block beside the top. */
    public static void throwOverTop(Level level, BlockPos top, Direction over, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, top.getX() + 0.5, top.getY() + 1.05, top.getZ() + 0.5, stack);
        entity.setDeltaMovement(over.getStepX() * 0.1, 0.22, over.getStepZ() * 0.1);
        entity.setDefaultPickUpDelay();
        entity.syncVelocity = true;
        level.addFreshEntity(entity);
    }

    /** No item underneath within {@link #SPACING} of {@code position}. */
    public boolean hasRoom(float position) {
        for (TransportedItemStack item : items)
            if (Math.abs(item.beltPosition - position) < SPACING)
                return false;
        return true;
    }

    /** Sticks an item under the belt. */
    public void add(TransportedItemStack item) {
        item.prevBeltPosition = item.beltPosition;
        item.prevSideOffset = item.sideOffset;
        items.add(item);
        belt.notifyUpdate();
    }

    /** The item under this segment, if one is there. */
    @Nullable
    public TransportedItemStack at(int segment, Predicate<ItemStack> filter) {
        for (TransportedItemStack item : items)
            if (item.beltPosition >= segment && item.beltPosition <= segment + 1 && !item.stack.isEmpty()
                && filter.test(item.stack))
                return item;
        return null;
    }

    /** Takes {@code count} of an item off (all of it at most). */
    public ItemStack take(TransportedItemStack item, int count) {
        ItemStack taken = item.stack.split(Math.min(count, item.stack.getCount()));
        if (item.stack.isEmpty())
            items.remove(item);
        belt.notifyUpdate();
        return taken;
    }

    /** Where an item underneath is: hanging below the belt, or off the back of an upright one. */
    public Vec3 worldPosition(float offset) {
        Vec3 center = BeltHelper.getVectorForOffset(belt, offset);
        if (StickyBelt.isStickyVertical(belt)) {
            Direction face = StickyBelt.laneFace(belt.getBlockState(), true);
            return center.add(face.getStepX() * 0.6, 0, face.getStepZ() * 0.6);
        }
        return center.add(0, -0.6, 0);
    }

    /** Everything underneath falls off: the belt broke, or its coat was washed off. */
    public void dropAll() {
        Level level = belt.getLevel();
        if (level == null || items.isEmpty())
            return;
        if (!level.isClientSide())
            for (TransportedItemStack item : items) {
                Vec3 at = worldPosition(item.beltPosition);
                ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, item.stack);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.setDefaultPickUpDelay();
                level.addFreshEntity(entity);
            }
        items.clear();
        belt.notifyUpdate();
    }

    public void write(ValueOutput output) {
        if (!items.isEmpty()) {
            ValueOutput.TypedOutputList<TransportedItemStack> list = output.list("Items", TransportedItemStack.CODEC);
            items.forEach(list::add);
        }
    }

    public void read(ValueInput input) {
        items.clear();
        input.listOrEmpty("Items", TransportedItemStack.CODEC).forEach(items::add);
    }
}
