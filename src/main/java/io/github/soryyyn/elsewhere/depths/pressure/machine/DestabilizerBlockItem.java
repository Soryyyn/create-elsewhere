package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.content.processing.AssemblyOperatorBlockItem;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Clicked on top of a Basin, the Destabilizer goes one block above it, with the gap its hood needs, as Create's Mechanical Mixer does. */
public class DestabilizerBlockItem extends AssemblyOperatorBlockItem {
    public DestabilizerBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Create's machines also work over belts and Depots, a Destabilizer only over a Basin. */
    @Override
    protected boolean operatesOn(LevelReader level, BlockPos pos, BlockState state) {
        return BasinBlock.isBasin(level, pos);
    }
}
