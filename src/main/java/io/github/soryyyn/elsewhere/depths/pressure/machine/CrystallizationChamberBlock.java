package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A glass column that stacks into a pillar of up to five. Each layer knows how far up the pillar it is from the layer
 * under it, so a sixth starts a new pillar and breaking one in the middle splits it in two.
 */
public class CrystallizationChamberBlock extends Block implements IBE<CrystallizationChamberBlockEntity>, ItemInventoryProvider<CrystallizationChamberBlockEntity>,
    FluidInventoryProvider<CrystallizationChamberBlockEntity> {
    /** How many layers are under this one in its pillar. */
    public static final IntegerProperty STOREY = IntegerProperty.create("storey", 0, CrystallizationChamberBlockEntity.MAX_HEIGHT - 1);
    /** Whether this is the pillar's top layer, which has the lid. */
    public static final BooleanProperty TOP = BooleanProperty.create("top");

    public CrystallizationChamberBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STOREY, 0).setValue(TOP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STOREY, TOP);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour,
        BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        return directionToNeighbour.getAxis().isVertical() ? joined(state, level, pos) : state;
    }

    private BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        int storey = below.getBlock() == this ? (below.getValue(STOREY) + 1) % CrystallizationChamberBlockEntity.MAX_HEIGHT : 0;
        boolean top = storey == CrystallizationChamberBlockEntity.MAX_HEIGHT - 1 || level.getBlockState(pos.above()).getBlock() != this;
        return state.setValue(STOREY, storey).setValue(TOP, top);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrystallizationChamberBlockEntity chamber))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (stack.is(Items.WATER_BUCKET)) {
            if (chamber.water().getMaxAmountPerStack() - chamber.water().getFluid().getAmount() < CrystallizationChamberBlockEntity.WATER * UnstableMatterTank.MB)
                return InteractionResult.CONSUME;
            if (!level.isClientSide()) {
                chamber.water().fill(CrystallizationChamberBlockEntity.WATER);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            }
            return InteractionResult.SUCCESS;
        }
        if (Seed.of(stack) == null)
            return stack.getItem() instanceof VacuumCanisterItem ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        if (!chamber.add(player.hasInfiniteMaterials() ? stack.copy() : stack))
            return InteractionResult.CONSUME;
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrystallizationChamberBlockEntity chamber)
            || chamber.hold().getItem(CrystallizationChamberBlockEntity.SHARDS).isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            player.getInventory().placeItemBackInInventory(chamber.takeShards(), Prediction.SERVER_ONLY);
            level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.8F, 1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, CrystallizationChamberBlockEntity chamber,
        @Nullable Direction side) {
        return chamber.hold();
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state, CrystallizationChamberBlockEntity chamber,
        @Nullable Direction side) {
        return chamber.water();
    }

    @Override
    public Class<CrystallizationChamberBlockEntity> getBlockEntityClass() {
        return CrystallizationChamberBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CrystallizationChamberBlockEntity> getBlockEntityType() {
        return PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY;
    }
}
