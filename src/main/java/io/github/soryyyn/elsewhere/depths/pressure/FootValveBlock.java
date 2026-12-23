package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The lower end of a vacuum line that hangs in the void: it lets the void pull on the line, and never wears out. */
public class FootValveBlock extends Block implements IBE<FootValveBlockEntity> {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 13, 3, 13, 16, 13), Block.box(2, 2, 2, 14, 13, 14));

    public FootValveBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Class<FootValveBlockEntity> getBlockEntityClass() {
        return FootValveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FootValveBlockEntity> getBlockEntityType() {
        return PressureBlocks.FOOT_VALVE_ENTITY;
    }
}
