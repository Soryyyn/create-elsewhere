package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** A Vacuum Tank that is always full ({@link CreativeVacuumTankBlockEntity}). It joins only its own kind. */
public class CreativeVacuumTankBlock extends VacuumTankBlock {
    public CreativeVacuumTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ATM, (int) Pressure.DEEPEST));
    }

    @Override
    public BlockEntityType<? extends VacuumTankBlockEntity> getBlockEntityType() {
        return PressureBlocks.CREATIVE_VACUUM_TANK_ENTITY;
    }
}
