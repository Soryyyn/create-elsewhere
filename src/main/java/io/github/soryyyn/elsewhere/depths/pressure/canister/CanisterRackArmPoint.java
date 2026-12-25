package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.content.kinetics.mechanicalArm.ArmAngleTarget;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where Mechanical Arms set a canister down in a Canister Rack, and take it out: through an open side that looks to them, as the roof is in the way. */
public class CanisterRackArmPoint extends ArmInteractionPoint {
    /** How high the middle of the canister is that stands there. */
    private static final double MIDDLE = 8.4 / 16;

    private CanisterRackArmPoint(Type type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    protected Vec3 getInteractionPositionVector() {
        return Vec3.atBottomCenterOf(pos).add(0, MIDDLE, 0);
    }

    @Override
    public ArmAngleTarget getTargetAngles(BlockPos arm, boolean ceiling) {
        Vec3 way = Vec3.atLowerCornerOf(pos.subtract(arm));
        Direction in = Direction.Plane.HORIZONTAL.stream().max(Comparator.comparing((Direction ahead) -> way.dot(ahead.getUnitVec3()) > 0 && isOpen(ahead.getOpposite(), arm))
            .thenComparingDouble(ahead -> way.dot(ahead.getUnitVec3()))).orElseThrow();
        return new ArmAngleTarget(arm, getInteractionPositionVector(), in, ceiling);
    }

    private boolean isOpen(Direction side, BlockPos arm) {
        BlockPos there = pos.relative(side);
        return there.equals(arm) || level.getBlockState(there).getCollisionShape(level, there).isEmpty();
    }

    public static class Type extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.getBlock() instanceof CanisterRackBlock;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new CanisterRackArmPoint(this, level, pos, state);
        }
    }
}
