package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.zurrtum.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Arms reach it as they reach a Train Station: they lay schedules on top, and Stabilized Matter goes in from there too. */
public class UnstableStationArmPoint extends AllArmInteractionPointTypes.DepotType {
    @Override
    public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
        return state.is(PressureMachines.UNSTABLE_STATION);
    }
}
