package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.MovingParts;
import io.github.soryyyn.elsewhere.registry.PressureMachines;

/** The client side of the Intake. */
public final class IntakeClient {
    private IntakeClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.INTAKE_ENTITY, IntakeGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.INTAKE_ENTITY, IntakeFlaps::new);
        MovingParts.register(PressureMachines.INTAKE_ENTITY, new IntakeParts());
    }
}
