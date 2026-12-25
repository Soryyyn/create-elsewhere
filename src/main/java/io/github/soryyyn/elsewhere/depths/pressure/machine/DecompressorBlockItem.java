package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.content.processing.AssemblyOperatorBlockItem;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Clicked on top of a Basin, the Decompressor goes one block above it, with the gap its hood needs, as Create's Mechanical Mixer does. */
public class DecompressorBlockItem extends AssemblyOperatorBlockItem {
    public DecompressorBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Create's machines also work over belts and Depots, a Decompressor only over a Basin. */
    @Override
    protected boolean operatesOn(LevelReader level, BlockPos pos, BlockState state) {
        return BasinBlock.isBasin(level, pos);
    }
}
