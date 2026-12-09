package io.github.soryyyn.sticky.harvest;

import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Comb Hive: a beehive for vanilla bees that fills combs instead of a honey level. It holds up to {@link #SLOTS}
 * combs; every {@link StickyConfig#NECTAR_PER_COMB} loads of nectar the bees bring in cap the next empty one. Capped
 * combs come out, empty ones go in: by hand, or by hopper, funnel or Mechanical Arm (like a composter, the combs are
 * counted in the block state, so the vanilla beehive block entity, which bees look for, stays as it is).
 *
 * <p>The honey level of a vanilla hive is the nectar towards the next comb here. Without an empty comb it fills to 5
 * like a vanilla hive (and shears or a bottle still harvest it).
 */
public class CombHiveBlock extends BeehiveBlock implements WorldlyContainerHolder {
    public static final int SLOTS = 4;
    /** Combs in the hive, empty and capped. */
    public static final IntegerProperty COMBS = IntegerProperty.create("combs", 0, SLOTS);
    /** Of those, capped (full of honey). */
    public static final IntegerProperty CAPPED = IntegerProperty.create("capped", 0, SLOTS);

    public CombHiveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(COMBS, 0).setValue(CAPPED, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COMBS, CAPPED);
    }

    public static int combs(BlockState state) {
        return state.getValue(COMBS);
    }

    public static int capped(BlockState state) {
        return Math.min(state.getValue(CAPPED), combs(state));
    }

    public static int empty(BlockState state) {
        return combs(state) - capped(state);
    }

    /** The state with {@code empty} empty and {@code capped} capped combs. */
    public static BlockState with(BlockState state, int empty, int capped) {
        return state.setValue(COMBS, empty + capped).setValue(CAPPED, capped);
    }

    /** Nectar caps an empty comb once there is enough of it (also when an empty comb goes in to waiting nectar). */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide() || !state.is(this))
            return;
        int nectar = state.getValue(HONEY_LEVEL);
        if (nectar >= StickyConfig.NECTAR_PER_COMB && empty(state) > 0)
            level.setBlock(pos, with(state, empty(state) - 1, capped(state) + 1)
                .setValue(HONEY_LEVEL, nectar - StickyConfig.NECTAR_PER_COMB), Block.UPDATE_ALL);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(StickyItems.EMPTY_COMB))
            return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND
                : super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (combs(state) >= SLOTS)
            return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            level.setBlock(pos, with(state, empty(state) + 1, capped(state)), Block.UPDATE_ALL);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 1, 1.2f);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * With an empty hand: a capped comb comes out (sneaking: an empty one). Taking honey without smoke under the hive
     * angers the bees, as with a vanilla hive.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        boolean honey = !player.isShiftKeyDown();
        if (honey ? capped(state) == 0 : empty(state) == 0)
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            BlockState taken = honey ? with(state, empty(state), capped(state) - 1)
                : with(state, empty(state) - 1, capped(state));
            level.setBlock(pos, taken, Block.UPDATE_ALL);
            player.getInventory().placeItemBackInInventory(new ItemStack(honey ? StickyItems.CAPPED_COMB
                : StickyItems.EMPTY_COMB), Prediction.SERVER_ONLY);
            level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 1, 1.2f);
            if (honey && !CampfireBlock.isSmokeyPos(level, pos)
                && level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive && !hive.isEmpty())
                hive.emptyAllLivingFromHive(player, taken, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
        }
        return InteractionResult.SUCCESS;
    }

    /** The combs fall out when the hive goes. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
        boolean movedByPiston) {
        double x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (empty(state) > 0)
            Containers.dropItemStack(level, x, y, z, new ItemStack(StickyItems.EMPTY_COMB, empty(state)));
        if (capped(state) > 0)
            Containers.dropItemStack(level, x, y, z, new ItemStack(StickyItems.CAPPED_COMB, capped(state)));
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    /** A comparator reads the capped combs: 0, 3, 7, 11, 15. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return capped(state) * 15 / SLOTS;
    }

    @Override
    public WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        return new CombHiveContainer(level, pos);
    }
}
