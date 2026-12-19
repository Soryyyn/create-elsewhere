package io.github.soryyyn.elsewhere.end;

import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.fluid.LiquidOutlet;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pointed stone that sweats Gloam in the End, where the void is under it. Now and then a drop swells on its tip, lets go and
 * rises into the first block above that takes liquids.
 */
public class GloamthornBlock extends Block {
    /** How long a drop swells before it lets go, in ticks. */
    public static final int SWELL_TICKS = 24;
    private static final float TIP = 14 / 16f;
    private static final VoxelShape SHAPE = Shapes.or(column(10, 0, 5), column(6, 5, 10), column(3, 10, 14));

    public GloamthornBlock(Properties properties) {
        super(properties);
    }

    /** How long a drop takes up through {@code blocks} of air, in ticks. */
    public static int riseTicks(double blocks) {
        return 8 + Mth.ceil(blocks * 5);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.dimension() != Level.END || level.getBlockTicks().hasScheduledTick(pos, this))
            return;
        int free = freeAbove(level, pos);
        level.blockEvent(pos, this, 0, free);
        level.scheduleTick(pos, this, SWELL_TICKS + riseTicks(free));
    }

    private static int freeAbove(Level level, BlockPos pos) {
        for (int up = 0; up < ElsewhereConfig.GLOAMTHORN_BLOCKS; up++) {
            BlockPos above = pos.above(up + 1);
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty())
                return up;
        }
        return ElsewhereConfig.GLOAMTHORN_BLOCKS;
    }

    /** The drop arrives. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        LiquidOutlet above = LiquidOutlet.of(level, pos, Direction.UP, ElsewhereConfig.GLOAMTHORN_BLOCKS);
        if (above != null && above.pour(new FluidStack(ElsewhereFluids.GLOAM, ElsewhereConfig.GLOAMTHORN_MB * GloamTank.MB)) > 0)
            level.playSound(null, pos.above(above.gap() + 1), ElsewhereSounds.GLOAMTHORN_DRIP, SoundSource.BLOCKS, 0.8F, 1);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int free) {
        if (level.isClientSide())
            level.addParticle(ElsewhereParticleTypes.GLOAM_DROP, pos.getX() + 0.5, pos.getY() + TIP, pos.getZ() + 0.5, 0,
                free + 1 - TIP, 0);
        return true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.dimension() == Level.END && random.nextInt(12) == 0)
            level.addParticle(ElsewhereParticleTypes.GLOAM_RISE, pos.getX() + 0.35 + random.nextDouble() * 0.3,
                pos.getY() + 0.4 + random.nextDouble() * 0.4, pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.01, 0);
    }

    /** As onto pointed dripstone. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        entity.causeFallDamage(fallDistance + 2.5, 2, level.damageSources().stalagmite());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
        Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
            : super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
