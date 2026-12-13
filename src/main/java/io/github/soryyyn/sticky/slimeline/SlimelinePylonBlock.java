package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Holds Slimeline hoses up (see {@link SlimelinePylonBlockEntity}): a copper base, a post and an ooze socket on top
 * where the hoses hang. Squeezers and Ooze Engines sit on its base; it joins the Slime Accumulators it touches.
 */
public class SlimelinePylonBlock extends Block implements IBE<SlimelinePylonBlockEntity>, IWrenchable {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 9, 16), Block.column(6, 9, 13),
        Block.column(8, 13, 16));

    public SlimelinePylonBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Class<SlimelinePylonBlockEntity> getBlockEntityClass() {
        return SlimelinePylonBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SlimelinePylonBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.SLIMELINE_PYLON;
    }
}
