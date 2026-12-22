package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** The client side of the Condenser, the Crystallization Chamber and the Bell Jar. */
public final class MachinesClient {
    private MachinesClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, CondenserGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, ChamberGoggles::new);
        BlockEntityRendererRegistry.register(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, CrystallizationChamberRenderer::new);
        BlockEntityBehaviour.addClient(PressureMachines.BELL_JAR_ENTITY, BellJarGoggles::new);
        BellJarRenderer.init();
        BlockEntityRendererRegistry.register(PressureMachines.BELL_JAR_ENTITY, BellJarRenderer::new);
    }
}
