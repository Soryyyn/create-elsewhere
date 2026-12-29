package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.content.contraptions.render.ClientContraption;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.MovingParts;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeMovement;
import io.github.soryyyn.elsewhere.depths.pressure.intake.MovingIntakePayload;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** The client side of the Intake. */
public final class IntakeClient {
    private IntakeClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.INTAKE_ENTITY, IntakeGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.INTAKE_ENTITY, IntakeFlaps::new);
        MovingParts.register(PressureMachines.INTAKE_ENTITY, new IntakeParts());
        IntakeMovement.shows = intake -> {
            if (ClientContraption.getBlockEntityClientSide(intake.contraption(), intake.pos()) instanceof IntakeBlockEntity block
                && block.getBehaviour(AnimationBehaviour.TYPE) instanceof IntakeFlaps flaps)
                flaps.tick(intake.contraption().entity.level(), intake);
        };
        ClientPlayNetworking.registerGlobalReceiver(MovingIntakePayload.TYPE, (news, context) -> news.apply(context.player().level()));
    }
}
