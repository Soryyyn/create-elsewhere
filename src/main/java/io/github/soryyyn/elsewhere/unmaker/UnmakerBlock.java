package io.github.soryyyn.elsewhere.unmaker;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Takes items apart into what they were crafted from (see {@link UnmakerBlockEntity}). The shaft goes through two of its
 * sides, pipes with Gloam join the other two, items go in anywhere but on top, where their parts rise out.
 */
public class UnmakerBlock extends HorizontalAxisKineticBlock implements IBE<UnmakerBlockEntity>,
    FluidInventoryProvider<UnmakerBlockEntity>, ItemInventoryProvider<UnmakerBlockEntity> {
    public UnmakerBlock(Properties properties) {
        super(properties);
    }

    public static boolean hasPipeTowards(BlockState state, Direction side) {
        return side.getAxis().isHorizontal() && side.getAxis() != state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (held.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (GloamTank.holdsBucket(held))
            return onBlockEntityUseItemOn(level, pos, unmaker -> unmaker.pourIn(player, hand, held));
        if (held.is(AllItems.WRENCH) || hit.getDirection() == Direction.UP)
            return InteractionResult.PASS;
        return onBlockEntityUseItemOn(level, pos, unmaker -> unmaker.putIn(player, held));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return onBlockEntityUse(level, pos, unmaker -> unmaker.takeOut(player));
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        UnmakerBlockEntity unmaker, @Nullable Direction side) {
        return side == null || hasPipeTowards(state, side) ? unmaker.tank() : null;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, UnmakerBlockEntity unmaker,
        @Nullable Direction side) {
        return side == Direction.UP ? unmaker.leaving() : unmaker.input();
    }

    @Override
    public Class<UnmakerBlockEntity> getBlockEntityClass() {
        return UnmakerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends UnmakerBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.UNMAKER;
    }
}
