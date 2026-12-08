package io.github.soryyyn.sticky.bee;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.mixin.BeeAccessor;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Nether, End and Sculk bees pollinate only their own flowers, so they make honey at home: crimson bees crimson fungus
 * and roots, warped bees warped fungus, roots and sprouts, End bees chorus flowers, Sculk bees sculk sensors
 * ({@code create_sticky:bee_flowers/<bee>} block tags). With nectar they grow what's below them like plain bees grow crops: nether wart, chorus flowers
 * ({@code create_sticky:bee_growables/<bee>}). Every other bee pollinates and grows as vanilla's.
 */
public final class BeeFlowers {
    private static final Map<BeeVariant, TagKey<Block>> FLOWERS = tags("bee_flowers/",
        EnumSet.of(BeeVariant.CRIMSON, BeeVariant.WARPED, BeeVariant.END, BeeVariant.SCULK));
    private static final Map<BeeVariant, TagKey<Block>> GROWABLES = tags("bee_growables/",
        EnumSet.of(BeeVariant.CRIMSON, BeeVariant.WARPED, BeeVariant.END));
    private static final int MAX_GROWN = 10;

    private BeeFlowers() {
    }

    /** Whether {@code bee} pollinates {@code state}. */
    public static boolean attracts(Bee bee, BlockState state) {
        TagKey<Block> flowers = FLOWERS.get(Bees.variant(bee));
        return flowers == null ? Bee.attractsBees(state) : state.is(flowers);
    }

    /** Grows {@code state} at {@code pos} one step, as a bee with nectar does; false if it can't. */
    public static boolean grow(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof ChorusFlowerBlock) {
            state.randomTick(level, pos, level.getRandom());
            return true;
        }
        for (Property<?> property : state.getProperties())
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                int value = state.getValue(age);
                if (value >= age.getPossibleValues().getLast())
                    return false;
                level.setBlockAndUpdate(pos, state.setValue(age, value + 1));
                return true;
            }
        return false;
    }

    private static Map<BeeVariant, TagKey<Block>> tags(String folder, Set<BeeVariant> variants) {
        Map<BeeVariant, TagKey<Block>> tags = new EnumMap<>(BeeVariant.class);
        for (BeeVariant variant : variants)
            tags.put(variant, TagKey.create(Registries.BLOCK, CreateSticky.asResource(folder + variant.getSerializedName())));
        return tags;
    }

    /** Nether and End bees' growing, beside vanilla's crop growing (which finds nothing of theirs). */
    public static class GrowGoal extends Goal {
        private final Bee bee;

        public GrowGoal(Bee bee) {
            this.bee = bee;
        }

        @Override
        public boolean canUse() {
            return GROWABLES.containsKey(Bees.variant(bee)) && bee.hasNectar() && !bee.isAngry()
                && ((BeeAccessor) bee).sticky$cropsGrown() < MAX_GROWN && bee.getRandom().nextFloat() >= 0.3F;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            if (bee.getRandom().nextInt(adjustedTickDelay(30)) != 0 || !(bee.level() instanceof ServerLevel level))
                return;
            TagKey<Block> growables = GROWABLES.get(Bees.variant(bee));
            for (int down = 1; down <= 2; down++) {
                BlockPos pos = bee.blockPosition().below(down);
                BlockState state = level.getBlockState(pos);
                if (state.is(growables) && grow(level, pos, state)) {
                    level.levelEvent(2011, pos, 15);
                    ((BeeAccessor) bee).sticky$grewCrop();
                    return;
                }
            }
        }
    }
}
