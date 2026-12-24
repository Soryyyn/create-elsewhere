package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The lower end of a vacuum line that hangs in the void: it lets the void pull on the line, and never wears out. */
public class FootValveBlock extends Block implements IBE<FootValveBlockEntity> {
    public FootValveBlock(Properties properties) {
        super(properties);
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
