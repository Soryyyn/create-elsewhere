package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The Umbra tree's sapling: lives on Umbra Grass only, grows like a poplar sapling (bone meal too). */
public class UmbraSaplingBlock extends SaplingBlock {
    public UmbraSaplingBlock(Properties properties) {
        super(UmbraWood.TREE_GROWER, properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(ElsewhereBlocks.UMBRA_GRASS);
    }
}
