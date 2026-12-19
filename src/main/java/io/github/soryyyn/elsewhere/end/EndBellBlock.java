package io.github.soryyyn.elsewhere.end;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The flower of an End biome. It glows, and motes of light rise off it. */
public class EndBellBlock extends EndGrassBlock {
    private final int light;

    public EndBellBlock(int light, Properties properties) {
        super(properties);
        this.light = light;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0)
            EndBloomBlock.mote(level, pos, 0.6, light, random);
    }
}
