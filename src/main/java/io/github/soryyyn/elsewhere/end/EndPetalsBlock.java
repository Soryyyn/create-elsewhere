package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.registry.EndBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Up to four small blossoms flat on the ground of an End biome. */
public class EndPetalsBlock extends FlowerBedBlock {
    private static final int HIGH = 3;

    public EndPetalsBlock(Properties properties) {
        super(properties, HIGH);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(EndBlocks.GRASS_GROWS_ON);
    }
}
