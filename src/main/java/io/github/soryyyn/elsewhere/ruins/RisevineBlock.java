package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The tip of a Risevine: it grows upward, like Twisting Vines. */
public class RisevineBlock extends GrowingPlantHeadBlock {
    public RisevineBlock(Properties properties) {
        super(properties, Direction.UP, column(8, 0, 15), false, 0.1);
    }

    @Override
    protected Block getBodyBlock() {
        return RuinsBlocks.RISEVINE_PLANT;
    }

    @Override
    protected boolean canGrowInto(BlockState state) {
        return state.isAir();
    }

    @Override
    protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
        return 1 + random.nextInt(4);
    }
}
