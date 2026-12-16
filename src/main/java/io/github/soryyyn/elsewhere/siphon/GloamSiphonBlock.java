package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Gloam Siphon: a Gloam Gullet for liquids, one block wide and two long, in any of the six directions. This is the block
 * with its exit, which keeps everything and draws both; the other is {@link GloamSiphonEntryBlock}. Breaking either
 * breaks both.
 */
public class GloamSiphonBlock extends SiphonPartBlock implements IBE<GloamSiphonBlockEntity> {
    public GloamSiphonBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this))
            level.scheduleTick(pos, this, 1);
    }

    /** Puts down the entry if a command placed only this block. Schematics, structures and clones place both themselves. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (hasOther(level, pos, state))
            return;
        if (level.getBlockState(other(pos, state)).canBeReplaced())
            placeOther(level, pos, state);
        else
            level.destroyBlock(pos, true);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
        boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (hasOther(level, pos, state))
            level.removeBlock(other(pos, state), false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GloamSiphonShapes.exit(state.getValue(FACING));
    }

    @Override
    public Class<GloamSiphonBlockEntity> getBlockEntityClass() {
        return GloamSiphonBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GloamSiphonBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.GLOAM_SIPHON;
    }
}
