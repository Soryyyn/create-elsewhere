package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** Where Mechanical Arms set a canister down in a Canister Pump, and take it out. */
public class CanisterPumpArmPoint extends ArmInteractionPoint {
    /** A pixel over the middle of the canister that stands there. */
    private static final double GRIP = 10.9 / 16;

    private CanisterPumpArmPoint(Type type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    protected Vec3 getInteractionPositionVector() {
        return Vec3.atBottomCenterOf(pos).add(0, GRIP, 0);
    }

    public static class Type extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.getBlock() instanceof CanisterPumpBlock && state.getValue(CanisterPumpBlock.HALF) == DoubleBlockHalf.LOWER;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new CanisterPumpArmPoint(this, level, pos, state);
        }
    }
}
