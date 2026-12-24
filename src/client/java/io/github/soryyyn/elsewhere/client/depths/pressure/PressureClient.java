package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.content.kinetics.base.SingleAxisRotatingVisual;
import com.zurrtum.create.client.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** The client side of the Void Lung, the Atmospheric Engine and the vacuum pump, receiver and regulator. */
public final class PressureClient {
    private PressureClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureBlocks.VOID_LUNG_ENTITY, LungGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.ATMOSPHERIC_ENGINE_ENTITY, EngineGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VOID_LUNG_ENTITY, lung -> new Gauge(lung, VoidLungBlock.ATM, true));
        BlockEntityBehaviour.addClient(PressureBlocks.ATMOSPHERIC_ENGINE_ENTITY, EngineStroke::new);
        Gauge.init();
        BlockEntityRendererRegistry.register(PressureBlocks.VOID_LUNG_ENTITY, VoidLungRenderer::new);
        VoidLungRenderer.init();
        AtmosphericEngineRig.init();
        VacuumLineModel.init();
        BlockEntityRendererRegistry.register(PressureBlocks.ATMOSPHERIC_ENGINE_ENTITY, AtmosphericEngineRenderer::new);
        SimpleBlockEntityVisualizer.builder(PressureBlocks.ATMOSPHERIC_ENGINE_ENTITY)
            .factory(AtmosphericEngineVisual::new).skipVanillaRender(engine -> true).apply();
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_PUMP_ENTITY, KineticTooltipBehaviour::new);
        BlockEntityRendererRegistry.register(PressureBlocks.VACUUM_PUMP_ENTITY, VacuumPumpRenderer::new);
        SimpleBlockEntityVisualizer.builder(PressureBlocks.VACUUM_PUMP_ENTITY)
            .factory(SingleAxisRotatingVisual.ofZ(VacuumPumpRenderer.COG)).skipVanillaRender(pump -> true).apply();
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_RECEIVER_ENTITY, ReceiverGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_RECEIVER_ENTITY, receiver -> new Gauge(receiver, VacuumReceiverBlock.ATM, true));
        BlockEntityRendererRegistry.register(PressureBlocks.VACUUM_RECEIVER_ENTITY, VacuumReceiverRenderer::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_REGULATOR_ENTITY, RegulatorGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_REGULATOR_ENTITY, RegulatorGauge::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_REGULATOR_ENTITY, RegulatorValue::new);
        BlockEntityRendererRegistry.register(PressureBlocks.VACUUM_REGULATOR_ENTITY, context -> new VacuumRegulatorRenderer());
        VacuumRegulatorRenderer.init();
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_LINE_ENTITY, LineGoggles::new);
        BlockEntityRendererRegistry.register(PressureBlocks.VACUUM_LINE_ENTITY, context -> new VacuumLineRenderer());
        FootValveRenderer.init();
        BlockEntityBehaviour.addClient(PressureBlocks.FOOT_VALVE_ENTITY, FootValveGoggles::new);
        BlockEntityRendererRegistry.register(PressureBlocks.FOOT_VALVE_ENTITY, context -> new FootValveRenderer());
    }
}
