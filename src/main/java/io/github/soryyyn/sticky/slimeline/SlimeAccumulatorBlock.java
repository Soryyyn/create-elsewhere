package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block of a Slime Accumulator (see {@link SlimeAccumulatorBlockEntity}): placed next to others, they join like
 * Create's fluid tanks. Its faces between two of them are not drawn, so the slime inside shows as one.
 */
public class SlimeAccumulatorBlock extends Block implements IBE<SlimeAccumulatorBlockEntity>, IWrenchable {
    public SlimeAccumulatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (oldState.getBlock() == state.getBlock() || moved)
            return;
        withBlockEntityDo(level, pos, SlimeAccumulatorBlockEntity::updateConnectivity);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbour, Direction direction) {
        return neighbour.is(this) || super.skipRendering(state, neighbour, direction);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    public Class<SlimeAccumulatorBlockEntity> getBlockEntityClass() {
        return SlimeAccumulatorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SlimeAccumulatorBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.SLIME_ACCUMULATOR;
    }
}
