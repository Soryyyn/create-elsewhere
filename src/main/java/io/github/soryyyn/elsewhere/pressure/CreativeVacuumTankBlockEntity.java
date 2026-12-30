package io.github.soryyyn.elsewhere.pressure;

import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Always full of the strongest vacuum, however much is drawn from it, as Create's Creative Fluid Tank is of its fluid.
 * Being full, it takes nothing.
 */
public class CreativeVacuumTankBlockEntity extends VacuumTankBlockEntity {
    public CreativeVacuumTankBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.CREATIVE_VACUUM_TANK_ENTITY, pos, state);
    }

    @Override
    public Held held() {
        Held full = new Held();
        full.add(Held.STRONGEST, capacity());
        return full;
    }

    @Override
    public float drain(int strength, float most, boolean simulate) {
        return strength == Held.STRONGEST ? most : 0;
    }

    @Override
    public float drain(float most) {
        return most;
    }
}
