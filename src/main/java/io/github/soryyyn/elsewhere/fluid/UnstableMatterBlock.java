package io.github.soryyyn.elsewhere.fluid;

import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

/**
 * Unstable Matter in the world. Under open sky each block of it, source or flowing, is gone {@link #LIFETIME} ticks after it
 * appeared, so a pour climbs as a short column that vanishes from below. The fluid's own ticks make it flow; this
 * timer is a block tick, so the two don't get in each other's way, and it is saved with the chunk.
 */
public class UnstableMatterBlock extends FluidBlock {
    public static final int LIFETIME = 80;

    public UnstableMatterBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!(level instanceof ServerLevel server))
            return;
        boolean pouredOverFlowing = state.getFluidState().isSource() && !oldState.getFluidState().isSource();
        if (!oldState.is(this) || pouredOverFlowing)
            stopTimer(server, pos);
        if (UnstableMatterFluid.openSky(server, pos))
            server.scheduleTick(pos, this, LIFETIME);
    }

    /** A scheduled tick outlives its block: Unstable Matter poured here again would get what is left of the old one's time. */
    private void stopTimer(ServerLevel level, BlockPos pos) {
        if (level.getBlockTicks().hasScheduledTick(pos, this))
            level.getBlockTicks().clearArea(new BoundingBox(pos));
    }

    /**
     * Starts the timers of the Unstable Matter at {@code pos} and all of it below, whose roof is gone, up to the first that
     * already has one.
     */
    void roofGone(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos below = pos.mutable();
        while (level.getBlockState(below).is(this) && !level.getBlockTicks().hasScheduledTick(below, this)) {
            level.scheduleTick(below.immutable(), this, LIFETIME);
            below.move(Direction.DOWN);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!UnstableMatterFluid.openSky(level, pos)) {
            // roofed over meanwhile: under open sky nothing checked whether it is still fed
            Fluid fluid = state.getFluidState().getType();
            level.scheduleTick(pos, fluid, fluid.getTickDelay(level));
            return;
        }
        // not removeBlock: it puts the fluid back
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 7,
            0.4, 0.4, 0.4, 0.01);
    }
}
