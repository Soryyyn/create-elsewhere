package io.github.soryyyn.elsewhere.gullet;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.item.ItemOutlet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * What takes the packages that fall out of a Gloam Gullet: the first block below its middle, if that can take items from
 * above, like a chute does it.
 */
record GulletOutlet(Level level, BlockPos pos, ItemOutlet outlet) {
    /** How deep a package goes into a block that swallows it, in blocks. */
    private static final float INSIDE = 0.7f;

    static @Nullable GulletOutlet below(Level level, BlockPos center) {
        for (int i = 1; i <= ElsewhereConfig.GULLET_DROP_BLOCKS; i++) {
            BlockPos pos = center.below(i);
            if (!level.isLoaded(pos))
                return null;
            ItemOutlet outlet = ItemOutlet.at(level, pos, Direction.UP);
            if (outlet != null)
                return new GulletOutlet(level, pos, outlet);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
                return null;
        }
        return null;
    }

    boolean hasRoom(ItemStack box) {
        return outlet.hasRoom(box);
    }

    boolean take(ItemStack box) {
        return outlet.insert(box).isEmpty();
    }

    boolean liesOn() {
        return outlet.belt() != null;
    }

    /** How far below the Gullet a package's underside ends up, in blocks. */
    float depth(BlockPos center) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        double top = shape.isEmpty() ? 1 : shape.max(Direction.Axis.Y);
        return (float) (center.getY() - pos.getY() - top) + (liesOn() ? 0 : INSIDE);
    }
}
