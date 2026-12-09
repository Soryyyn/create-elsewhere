package io.github.soryyyn.sticky.harvest;

import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Comb Hive as hoppers, funnels and Mechanical Arms see it, read from and written to its block state on every
 * call (like the composter's): slot 0 takes one empty comb at a time while there is room, slot 1 holds the capped
 * combs, which only come out. Empty combs never come out this way, capped ones never go in.
 */
public class CombHiveContainer implements WorldlyContainer {
    private static final int EMPTY_IN = 0;
    private static final int CAPPED_OUT = 1;
    private static final int[] SLOTS = {EMPTY_IN, CAPPED_OUT};
    private final LevelAccessor level;
    private final BlockPos pos;

    public CombHiveContainer(LevelAccessor level, BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    private BlockState state() {
        return level.getBlockState(pos);
    }

    private boolean valid() {
        return state().getBlock() instanceof CombHiveBlock;
    }

    private void set(int empty, int capped) {
        if (valid())
            level.setBlock(pos, CombHiveBlock.with(state(), empty, capped), Block.UPDATE_ALL);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @org.jspecify.annotations.Nullable Direction side) {
        return slot == EMPTY_IN && stack.is(StickyItems.EMPTY_COMB) && valid()
            && CombHiveBlock.combs(state()) < CombHiveBlock.SLOTS;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == CAPPED_OUT && stack.is(StickyItems.CAPPED_COMB);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return canPlaceItemThroughFace(slot, stack, null);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int getContainerSize() {
        return SLOTS.length;
    }

    @Override
    public boolean isEmpty() {
        return !valid() || CombHiveBlock.capped(state()) == 0;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot != CAPPED_OUT || !valid())
            return ItemStack.EMPTY;
        int capped = CombHiveBlock.capped(state());
        return capped == 0 ? ItemStack.EMPTY : new ItemStack(StickyItems.CAPPED_COMB, capped);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        if (slot != CAPPED_OUT || !valid() || count <= 0)
            return ItemStack.EMPTY;
        BlockState state = state();
        int taken = Math.min(count, CombHiveBlock.capped(state));
        if (taken == 0)
            return ItemStack.EMPTY;
        set(CombHiveBlock.empty(state), CombHiveBlock.capped(state) - taken);
        return new ItemStack(StickyItems.CAPPED_COMB, taken);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, Integer.MAX_VALUE);
    }

    /**
     * Slot 0: the empty combs put in join the hive's (as many as fit). Slot 1: how many capped combs there are now, as
     * many as fit beside the empty ones (a hopper that took one and could not keep it puts it back this way).
     */
    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!valid())
            return;
        BlockState state = state();
        int empty = CombHiveBlock.empty(state), capped = CombHiveBlock.capped(state);
        if (slot == EMPTY_IN && stack.is(StickyItems.EMPTY_COMB)) {
            int room = CombHiveBlock.SLOTS - empty - capped;
            set(empty + Math.min(room, stack.getCount()), capped);
        } else if (slot == CAPPED_OUT)
            set(empty, Math.min(CombHiveBlock.SLOTS - empty, stack.is(StickyItems.CAPPED_COMB) ? stack.getCount() : 0));
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
    }
}
