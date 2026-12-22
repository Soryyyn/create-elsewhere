package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** On a contraption no shaft drives a machine, so it goes on as strong as it was when it set off. */
abstract class LostMachineMovement extends MovementBehaviour {
    private final String strength;

    /** Takes how strong it was from this number in the machine's data. */
    LostMachineMovement(String strength) {
        this.strength = strength;
    }

    abstract void work(MovementContext context, BlockPos at, Direction facing, float strength);

    @Override
    public void startMoving(MovementContext context) {
        if (context.blockEntityData != null)
            context.data.putFloat(strength, context.blockEntityData.getFloatOr(strength, 0));
    }

    @Override
    public void tick(MovementContext context) {
        float strong = context.data.getFloatOr(strength, 0);
        if (context.position == null || strong == 0)
            return;
        Vec3 facing = context.rotation.apply(Vec3.atLowerCornerOf(context.state.getValue(LostMachineBlock.FACING).getUnitVec3i()));
        work(context, BlockPos.containing(context.position), Direction.getApproximateNearest(facing), strong);
    }

    static Object key(MovementContext context) {
        return List.of(context.contraption.entity.getId(), context.localPos);
    }
}
