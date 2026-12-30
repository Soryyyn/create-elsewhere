package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The lower end of a vacuum line over the edge of the End: it lets the void pull on the line, and never wears out. */
public class VoidTapBlock extends Block implements IBE<VoidTapBlockEntity> {
    public VoidTapBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<VoidTapBlockEntity> getBlockEntityClass() {
        return VoidTapBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VoidTapBlockEntity> getBlockEntityType() {
        return PressureBlocks.VOID_TAP_ENTITY;
    }
}
