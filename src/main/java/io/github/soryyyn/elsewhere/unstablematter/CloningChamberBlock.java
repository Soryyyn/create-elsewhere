package io.github.soryyyn.elsewhere.unstablematter;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Grows unstable copies of a mob, like a spawner (see {@link CloningChamberBlockEntity}): a full Sampling Syringe sets the mob,
 * and Unstable Matter is piped in from the top.
 */
public class CloningChamberBlock extends Block implements IBE<CloningChamberBlockEntity>, IWrenchable {
    public CloningChamberBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof SamplingSyringeItem))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        return onBlockEntityUseItemOn(level, pos, chamber -> chamber.inject(player, stack));
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof CloningChamberBlockEntity chamber ? chamber.comparatorOutput() : 0;
    }

    @Override
    public Class<CloningChamberBlockEntity> getBlockEntityClass() {
        return CloningChamberBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CloningChamberBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.CLONING_CHAMBER;
    }
}
