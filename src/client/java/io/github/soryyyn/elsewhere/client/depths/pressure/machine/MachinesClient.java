package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.client.depths.dome.DomeBubbleRenderer;
import io.github.soryyyn.elsewhere.client.depths.dome.VoidDomeGoggles;
import io.github.soryyyn.elsewhere.client.depths.dome.VoidDomeRenderer;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gauge;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** The client side of the Condenser, the Crystallization Chamber, the Decompressor and the Void Dome. */
public final class MachinesClient {
    private MachinesClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, CondenserGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, condenser -> new Gauge(condenser, CondenserBlock.ATM, false));
        BlockEntityRendererRegistry.register(PressureMachines.CONDENSER_ENTITY, context -> new GaugeRenderer<>(4, 0.5F));
        BlockEntityBehaviour.addClient(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, ChamberGoggles::new);
        BlockEntityRendererRegistry.register(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, CrystallizationChamberRenderer::new);
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, DecompressorGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, decompressor -> new Gauge(decompressor, null, true));
        BlockEntityBehaviour.addClient(PressureMachines.DECOMPRESSOR_ENTITY, DecompressorHood::new);
        DecompressorRenderer.init();
        BlockEntityRendererRegistry.register(PressureMachines.DECOMPRESSOR_ENTITY, context -> new DecompressorRenderer());
        BlockEntityBehaviour.addClient(PressureMachines.VOID_DOME_ENTITY, VoidDomeGoggles::new);
        VoidDomeRenderer.init();
        BlockEntityRendererRegistry.register(PressureMachines.VOID_DOME_ENTITY, context -> new VoidDomeRenderer());
        DomeBubbleRenderer.register();
    }
}
