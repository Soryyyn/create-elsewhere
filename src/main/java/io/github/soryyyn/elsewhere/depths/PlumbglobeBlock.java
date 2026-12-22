package io.github.soryyyn.elsewhere.depths;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The fruit of the Plumbwood: a lamp on a stalk. Motes fall off it. */
public class PlumbglobeBlock extends Block {
    private static final VoxelShape SHAPE = box(4, 3, 4, 12, 13, 12);

    public PlumbglobeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.getBlockState(pos.above()).isAir();
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction to,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return to == Direction.UP && neighbour.isAir() ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0)
            level.addParticle(ColorParticleOption.create(DepthsParticles.VOID_MOTE, 0xFFF773DB), pos.getX() + 0.25 + random.nextDouble() * 0.5,
                pos.getY() + 0.1, pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, -0.02, 0);
    }
}
