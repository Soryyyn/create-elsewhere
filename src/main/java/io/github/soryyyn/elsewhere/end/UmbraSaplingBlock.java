package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Umbra tree's sapling: lives on Umbra Grass only, grows like a poplar sapling (bone meal too), but in the dark:
 * the End has no daylight, so like a crimson fungus it needs no light to grow by itself.
 */
public class UmbraSaplingBlock extends SaplingBlock {
    public UmbraSaplingBlock(Properties properties) {
        super(UmbraWood.TREE_GROWER, properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(ElsewhereBlocks.UMBRA_GRASS);
    }

    /** Vanilla's sapling tick without its light check. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(TICK_CHANCE_FOR_SAPLING_GROWTH) == 0)
            advanceTree(level, pos, state, random);
    }
}
