package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Always full of what the bottom of the void gives, however much is drawn from it, as Create's Creative Fluid Tank is of its fluid.
 * Nothing pulls harder than it does, so pumps bring it nothing.
 */
public class CreativeVacuumTankBlockEntity extends VacuumTankBlockEntity {
    public CreativeVacuumTankBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.CREATIVE_VACUUM_TANK_ENTITY, pos, state);
    }

    @Override
    public Held held() {
        Held full = new Held();
        full.add(Held.BOTTOM, capacity());
        return full;
    }

    @Override
    public float drain(int strength, float most, boolean simulate) {
        return strength == Held.BOTTOM ? most : 0;
    }

    @Override
    public float drain(float most) {
        return most;
    }
}
