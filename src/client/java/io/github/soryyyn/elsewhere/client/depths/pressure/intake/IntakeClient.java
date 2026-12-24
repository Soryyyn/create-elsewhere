package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** The client side of the Intake. */
public final class IntakeClient {
    private IntakeClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.INTAKE_ENTITY, IntakeGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.INTAKE_ENTITY, IntakeFlaps::new);
        IntakeRenderer.init();
        BlockEntityRendererRegistry.register(PressureMachines.INTAKE_ENTITY, context -> new IntakeRenderer());
    }
}
