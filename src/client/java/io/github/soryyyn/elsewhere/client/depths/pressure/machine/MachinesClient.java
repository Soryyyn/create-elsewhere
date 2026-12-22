package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gauge;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** The client side of the Condenser, the Crystallization Chamber and the Decompressor. */
public final class MachinesClient {
    private MachinesClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, CondenserGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, condenser -> new Gauge(condenser, CondenserBlock.ATM, false));
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, CondenserLid::new);
        CondenserRenderer.init();
        BlockEntityRendererRegistry.register(PressureMachines.CONDENSER_ENTITY, context -> new CondenserRenderer());
        BlockEntityBehaviour.addClient(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, ChamberGoggles::new);
        BlockEntityRendererRegistry.register(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, CrystallizationChamberRenderer::new);
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, DecompressorGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, decompressor -> new Gauge(decompressor, null, true));
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, DecompressorHood::new);
        DecompressorRenderer.init();
        BlockEntityRendererRegistry.register(PressureMachines.DECOMPRESSOR_ENTITY, context -> new DecompressorRenderer());
    }
}
