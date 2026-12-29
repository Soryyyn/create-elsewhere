package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import java.util.function.Consumer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** An Intake on a contraption draws in what it is moved past: {@link MovingIntake}. Contraption Controls shut it, redstone does not reach it there. */
public class IntakeMovement extends MovementBehaviour {
    /** Moves the flaps of each block a tick on, on the client. */
    public static Consumer<MovingIntake> shows = intake -> {
    };

    /** Shut by them, it still has to slam its flaps and let go. */
    @Override
    public boolean mustTickWhileDisabled() {
        return true;
    }

    /** The contraption's shape is made once, so it stays the one of an open mouth. */
    @Override
    public void startMoving(MovementContext context) {
        BlockState open = context.state.setValue(IntakeBlock.POWERED, false).setValue(IntakeBlock.OPEN, true);
        context.contraption.getBlocks().put(context.localPos, new StructureBlockInfo(context.localPos, open, context.blockEntityData));
    }

    @Override
    public void tick(MovementContext context) {
        MovingIntake intake = MovingIntake.of(context);
        intake.tick();
        if (context.world.isClientSide())
            shows.accept(intake);
    }

    @Override
    public void stopMoving(MovementContext context) {
        if (!context.world.isClientSide())
            MovingIntake.of(context).stop();
    }

    @Override
    public void writeExtraData(MovementContext context) {
        MovingIntake.of(context).write();
    }
}
