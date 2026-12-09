package io.github.soryyyn.sticky.honey;

import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/**
 * Liquid Magma's block, lava ({@link LavaFluidEntry}): where water touches it from above or the side it hardens, as lava
 * does, but into magma: a source into a magma block, flowing into netherrack, and over soul soil beside blue ice into
 * basalt. Create's fluid block leaves hardening out.
 */
public class LavaFluidBlock extends FluidBlock {
    public LavaFluidBlock(FlowableFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!hardens(level, pos))
            super.onPlace(state, level, pos, oldState, moved);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
        @Nullable Orientation orientation, boolean moved) {
        if (!hardens(level, pos))
            super.neighborChanged(state, level, pos, neighbor, orientation, moved);
    }

    private static boolean hardens(Level level, BlockPos pos) {
        boolean soulSoil = level.getBlockState(pos.below()).is(Blocks.SOUL_SOIL);
        for (Direction direction : LiquidBlock.POSSIBLE_FLOW_DIRECTIONS) {
            BlockPos next = pos.relative(direction.getOpposite());
            Block becomes = level.getFluidState(next).is(FluidTags.WATER)
                ? level.getFluidState(pos).isSource() ? Blocks.MAGMA_BLOCK : Blocks.NETHERRACK
                : soulSoil && level.getBlockState(next).is(Blocks.BLUE_ICE) ? Blocks.BASALT : null;
            if (becomes != null) {
                level.setBlockAndUpdate(pos, becomes.defaultBlockState());
                level.levelEvent(LevelEvent.LAVA_FIZZ, pos, 0);
                return true;
            }
        }
        return false;
    }
}
