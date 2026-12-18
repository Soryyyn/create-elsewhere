package io.github.soryyyn.elsewhere.ruins;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A block that a renderer draws, or draws over. Its block entity holds nothing. */
abstract class DrawnBlock extends Block implements EntityBlock {
    private final Supplier<BlockEntityType<BlockEntity>> type;

    DrawnBlock(Properties properties, Supplier<BlockEntityType<BlockEntity>> type) {
        super(properties);
        this.type = type;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return type.get().create(pos, state);
    }
}
