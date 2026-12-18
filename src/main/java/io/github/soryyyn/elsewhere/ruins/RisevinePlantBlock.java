package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;

/** A Risevine below its tip. */
public class RisevinePlantBlock extends GrowingPlantBodyBlock {
    public RisevinePlantBlock(Properties properties) {
        super(properties, Direction.UP, column(8, 0, 16), false);
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return RuinsBlocks.RISEVINE;
    }
}
