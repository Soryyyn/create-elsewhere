package io.github.soryyyn.sticky.duster;

import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Blows pollen over the crops in front of it, like a bee would: driven by a shaft at its back, it dusts one growing
 * crop at a time in a 3x3 tunnel ahead. Faster shafts blow further. Pollen goes in by hand, funnel or hopper.
 */
public class PollenDusterBlock extends DirectionalKineticBlock implements IBE<PollenDusterBlockEntity>,
    ItemInventoryProvider<PollenDusterBlockEntity> {
    public PollenDusterBlock(Properties properties) {
        super(properties);
    }

    /** Blows where you look, so you place it at the edge of the field looking in; sneaking turns it around. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction look = context.getNearestLookingDirection();
        Player player = context.getPlayer();
        return defaultBlockState().setValue(FACING,
            player != null && player.isShiftKeyDown() ? look.getOpposite() : look);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, duster -> duster.use(player, hand, stack));
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        PollenDusterBlockEntity duster, @Nullable Direction side) {
        return duster.pollen;
    }

    @Override
    public Class<PollenDusterBlockEntity> getBlockEntityClass() {
        return PollenDusterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PollenDusterBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.POLLEN_DUSTER;
    }
}
