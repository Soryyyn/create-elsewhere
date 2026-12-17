package io.github.soryyyn.elsewhere.gloam;

import com.zurrtum.create.content.kinetics.base.KineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Grows gloam copies of a mob, like a spawner (see {@link CloningChamberBlockEntity}): a full Sampling Syringe sets the mob,
 * Gloam is piped in from the top, and a shaft below turns it.
 */
public class CloningChamberBlock extends KineticBlock implements IBE<CloningChamberBlockEntity>,
    ItemInventoryProvider<CloningChamberBlockEntity> {
    public CloningChamberBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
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

    /** Its Gel Cube slot (from the top) and the copper sheets of emptied cubes: {@link ChamberCubes}. */
    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        CloningChamberBlockEntity chamber, @Nullable Direction side) {
        return chamber.cubes();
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
