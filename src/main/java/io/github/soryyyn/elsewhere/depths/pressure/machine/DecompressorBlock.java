package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Pulls what lies in the Basin two blocks below it apart, at -10 atm, under a hood that slams down on the Basin. */
public class DecompressorBlock extends Block implements IBE<DecompressorBlockEntity> {
    public DecompressorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<DecompressorBlockEntity> getBlockEntityClass() {
        return DecompressorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DecompressorBlockEntity> getBlockEntityType() {
        return PressureMachines.DECOMPRESSOR_ENTITY;
    }
}
