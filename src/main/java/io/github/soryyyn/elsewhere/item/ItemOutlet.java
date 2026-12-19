package io.github.soryyyn.elsewhere.item;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.logistics.chute.ChuteBlockEntity;
import com.zurrtum.create.foundation.item.ItemHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** A block that takes items on one side, like a belt or a depot does, or into its slots. */
public record ItemOutlet(@Nullable DirectBeltInputBehaviour belt, @Nullable Container slots, Direction side) {
    public static @Nullable ItemOutlet at(Level level, BlockPos pos, Direction side) {
        if (!level.isLoaded(pos))
            return null;
        // a chute without a fan takes it from below too, and drops it right back
        if (side == Direction.DOWN && level.getBlockEntity(pos) instanceof ChuteBlockEntity chute && chute.getItemMotion() <= 0)
            return null;
        DirectBeltInputBehaviour belt = BlockEntityBehaviour.get(level, pos, DirectBeltInputBehaviour.TYPE);
        if (belt != null)
            return belt.canInsertFromSide(side) ? new ItemOutlet(belt, null, side) : null;
        Container slots = ItemHelper.getInventory(level, pos, side);
        return slots == null ? null : new ItemOutlet(null, slots, side);
    }

    /** What of it doesn't fit. */
    public ItemStack insert(ItemStack stack) {
        if (belt != null)
            return belt.handleInsertion(stack.copy(), side, false);
        return stack.copyWithCount(stack.getCount() - slots.insertExist(stack.copy(), side));
    }

    public boolean hasRoom(ItemStack stack) {
        return belt != null ? belt.handleInsertion(stack.copy(), side, true).isEmpty()
            : slots.countSpace(stack, stack.getCount(), side) >= stack.getCount();
    }
}
