package io.github.soryyyn.elsewhere.fluid;

import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Gloam in the world. Under open sky each block of it, source or flowing, is gone {@link #LIFETIME} ticks after it
 * appeared, so a pour climbs as a short column that vanishes from below. The fluid's own ticks make it flow; this
 * timer is a block tick, so the two don't get in each other's way, and it is saved with the chunk.
 */
public class GloamBlock extends FluidBlock {
    public static final int LIFETIME = 80;

    public GloamBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (GloamFluid.openSky(level, pos))
            startTimer(level, pos);
    }

    /** Does nothing while a timer is already running here: a block keeps the first one it got. */
    void startTimer(Level level, BlockPos pos) {
        level.scheduleTick(pos, this, LIFETIME);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!GloamFluid.openSky(level, pos))
            return;
        // not removeBlock: it puts the fluid back
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.sendParticles(ElsewhereParticleTypes.GLOAM_RISE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6,
            0.3, 0.3, 0.3, 0.02);
    }
}
