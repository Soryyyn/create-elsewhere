package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The light in the trees of an End biome. Motes rise off its top. */
public class EndBloomBlock extends Block {
    private final int light;

    /** @param light the colour of its motes */
    public EndBloomBlock(int light, Properties properties) {
        super(properties);
        this.light = light;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0 && level.getBlockState(pos.above()).isAir())
            mote(level, pos, 1.05, light, random);
    }

    public static ParticleOptions mote(int light) {
        return ColorParticleOption.create(ElsewhereParticleTypes.BLOOM_MOTE, light);
    }

    static void mote(Level level, BlockPos pos, double up, int light, RandomSource random) {
        level.addParticle(mote(light), pos.getX() + random.nextDouble(),
            pos.getY() + up, pos.getZ() + random.nextDouble(), 0, 0, 0);
    }
}
