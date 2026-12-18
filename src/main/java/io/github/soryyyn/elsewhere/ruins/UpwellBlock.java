package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A current stands on it that carries whoever steps in up. */
public class UpwellBlock extends Block implements EntityBlock {
    public UpwellBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new UpwellBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return type == RuinsBlocks.UPWELL_ENTITY
            ? (at, pos, blockState, entity) -> ((UpwellBlockEntity) entity).tick() : null;
    }
}
