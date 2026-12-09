package io.github.soryyyn.sticky.magma;

import com.zurrtum.create.AllItemTags;
import com.zurrtum.create.AllShapes;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.sticky.heat.HeatNetworks;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A Magma Burner ({@link MagmaBurnerBlockEntity}): fed by hand (whatever is in it, one at a time; sneak to place a
 * block against it instead), funnel, chute, belt or hopper, or Liquid Magma by pipe. Its heat is in
 * {@link BlazeBurnerBlock#HEAT_LEVEL}, the property basins and boilers read.
 */
public class MagmaBurnerBlock extends Block implements IBE<MagmaBurnerBlockEntity>, IWrenchable,
    ItemInventoryProvider<MagmaBurnerBlockEntity>, FluidInventoryProvider<MagmaBurnerBlockEntity> {

    public MagmaBurnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlazeBurnerBlock.HEAT_LEVEL);
    }

    /** It glows: a little when it only smoulders, brightly once it burns. */
    public static int light(BlockState state) {
        return switch (state.getValue(BlazeBurnerBlock.HEAT_LEVEL)) {
            case NONE -> 3;
            case SMOULDERING -> 8;
            default -> 15;
        };
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!level.isClientSide() && level.getBlockEntity(pos.above()) instanceof BasinBlockEntity basin)
            basin.notifyChangeOfContents();
        if (!old.is(this))
            HeatNetworks.markDirty(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        HeatNetworks.markDirty(level, pos);
    }

    /** A basin or boiler put on it or taken away: one target more or less on its network. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
        @Nullable Orientation orientation, boolean moved) {
        super.neighborChanged(state, level, pos, neighbor, orientation, moved);
        HeatNetworks.markDirty(level, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit) {
        // a wrench switches its mode, goggles read it: neither is food
        if (stack.isEmpty() || stack.is(AllItemTags.TOOLS_WRENCH))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        // what it won't eat is used as anywhere else: a block is placed against it
        MagmaBurnerBlockEntity burner = getBlockEntity(level, pos);
        if (burner == null || !burner.accepts(stack))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        int eaten = burner.feedByHand(stack);
        if (eaten == 0)
            return InteractionResult.FAIL;
        if (!player.isCreative()) {
            // a lava bucket comes back empty
            ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
            stack.shrink(eaten);
            if (remainder != null && eaten == 1) {
                ItemStack back = remainder.create();
                if (stack.isEmpty())
                    player.setItemInHand(hand, back);
                else if (!player.getInventory().add(back))
                    player.drop(back, false, Prediction.SERVER_ONLY);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.HEATER_BLOCK_SHAPE;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        MagmaBurnerBlockEntity burner, @Nullable Direction side) {
        return burner.feed;
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        MagmaBurnerBlockEntity burner, @Nullable Direction side) {
        return burner.magma;
    }

    @Override
    public Class<MagmaBurnerBlockEntity> getBlockEntityClass() {
        return MagmaBurnerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MagmaBurnerBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.MAGMA_BURNER;
    }
}
