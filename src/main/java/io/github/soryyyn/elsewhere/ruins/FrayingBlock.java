package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Bricks whose upper half comes apart into cubes. Crumbs rise off them. */
public class FrayingBlock extends Block {
    public FrayingBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0 && !level.getBlockState(pos.above()).isSolidRender())
            level.addParticle(ElsewhereParticleTypes.FALLSTONE_BIT, pos.getX() + random.nextDouble(),
                pos.getY() + 0.8 + random.nextDouble() * 0.3, pos.getZ() + random.nextDouble(), 0, 0.005, 0);
    }
}
