package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.foundation.item.ItemHelper;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * What takes the packages that fall out of a Gloam Gullet: the first block below its middle, if that can take items from
 * above, like a chute does it.
 */
record GulletOutlet(Level level, BlockPos pos, @Nullable DirectBeltInputBehaviour belt, @Nullable Container slots) {
    /** How deep a package goes into a block that swallows it, in blocks. */
    private static final float INSIDE = 0.7f;

    static @Nullable GulletOutlet below(Level level, BlockPos center) {
        for (int i = 1; i <= ElsewhereConfig.GULLET_DROP_BLOCKS; i++) {
            BlockPos pos = center.below(i);
            if (!level.isLoaded(pos))
                return null;
            DirectBeltInputBehaviour belt = BlockEntityBehaviour.get(level, pos, DirectBeltInputBehaviour.TYPE);
            if (belt != null)
                return belt.canInsertFromSide(Direction.UP) ? new GulletOutlet(level, pos, belt, null) : null;
            Container slots = ItemHelper.getInventory(level, pos, Direction.UP);
            if (slots != null)
                return new GulletOutlet(level, pos, null, slots);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
                return null;
        }
        return null;
    }

    boolean hasRoom(ItemStack box) {
        return belt != null ? belt.handleInsertion(box.copy(), Direction.UP, true).isEmpty()
            : slots.countSpace(box, 1, Direction.UP) > 0;
    }

    boolean take(ItemStack box) {
        return belt != null ? belt.handleInsertion(box.copy(), Direction.UP, false).isEmpty()
            : slots.insertExist(box.copy(), Direction.UP) > 0;
    }

    boolean liesOn() {
        return belt != null;
    }

    /** How far below the Gullet a package's underside ends up, in blocks. */
    float depth(BlockPos center) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        double top = shape.isEmpty() ? 1 : shape.max(Direction.Axis.Y);
        return (float) (center.getY() - pos.getY() - top) + (liesOn() ? 0 : INSIDE);
    }
}
