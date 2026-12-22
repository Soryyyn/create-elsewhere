package io.github.soryyyn.elsewhere.depths;

import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A vine that hangs in the void, as long as it likes. Some have glowing berries. */
public class PlumbvineBlock extends Block {
    public static final BooleanProperty BERRIES = BlockStateProperties.BERRIES;
    /** Whether nothing hangs on it. */
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 16, 13);

    public PlumbvineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BERRIES, false).setValue(TIP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BERRIES, TIP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.is(this) || above.is(DepthsBlocks.PLUMBWOOD_LEAVES) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction to,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (to == Direction.UP && !canSurvive(state, level, pos))
            return Blocks.AIR.defaultBlockState();
        return to == Direction.DOWN ? state.setValue(TIP, !neighbour.is(this) && !neighbour.is(DepthsBlocks.PLUMBGLOBE)) : state;
    }
}
