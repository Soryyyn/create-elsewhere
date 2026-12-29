package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import io.github.soryyyn.elsewhere.mixin.ExperienceOrbAccessor;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Turns what has come up to a mouth into items, and leaves in the air what those that pass them on find no room for. */
final class Swallowing {
    static final int POINTS_PER_NUGGET = 3;

    private Swallowing() {
    }

    /**
     * @param pass       puts items where they belong and gives back what finds no room
     * @param experience takes so many points, and says whether there was room for any of them
     */
    static void swallow(Entity entity, UnaryOperator<ItemStack> pass, IntPredicate experience) {
        switch (entity) {
            case ItemEntity item -> {
                ItemStack stack = item.getItem(), rest = pass.apply(stack);
                if (rest.isEmpty())
                    item.discard();
                else if (rest.getCount() < stack.getCount())
                    item.setItem(rest);
            }
            case PackageEntity parcel -> {
                if (pass.apply(parcel.getBox()).isEmpty())
                    parcel.discard();
            }
            case ExperienceOrb orb -> {
                if (experience.test(orb.getValue() * ((ExperienceOrbAccessor) orb).create_elsewhere$getCount()))
                    orb.discard();
            }
            default -> {
            }
        }
    }

    static void swallow(ServerLevel level, BlockState state, Vec3 at, UnaryOperator<ItemStack> pass) {
        List<ItemStack> drops = state.is(BlockTags.LEAVES) ? Block.getDrops(state, level, BlockPos.containing(at), null) : List.of(new ItemStack(state.getBlock()));
        for (ItemStack drop : drops) {
            ItemStack rest = pass.apply(drop);
            if (!rest.isEmpty())
                level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, rest));
        }
    }

    /** As Nuggets of Experience. Gives back the points that made none: too few for one, or without room. */
    static int nuggets(int points, UnaryOperator<ItemStack> pass) {
        while (points >= POINTS_PER_NUGGET) {
            ItemStack nuggets = new ItemStack(AllItems.EXP_NUGGET, Math.min(64, points / POINTS_PER_NUGGET));
            int rest = pass.apply(nuggets).getCount();
            points -= (nuggets.getCount() - rest) * POINTS_PER_NUGGET;
            if (rest > 0)
                break;
        }
        return points;
    }
}
