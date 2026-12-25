package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.content.kinetics.base.SingleAxisRotatingVisual;
import com.zurrtum.create.client.content.redstone.displayLink.source.SingleLineDisplaySourceRender;
import com.zurrtum.create.client.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.canister.CanisterFill;
import io.github.soryyyn.elsewhere.client.depths.pressure.canister.CanisterGoggles;
import io.github.soryyyn.elsewhere.client.depths.pressure.canister.CanisterPumpGoggles;
import io.github.soryyyn.elsewhere.client.depths.pressure.canister.CanisterPumpHood;
import io.github.soryyyn.elsewhere.client.depths.pressure.canister.CanisterPumpRenderer;
import io.github.soryyyn.elsewhere.client.depths.pressure.canister.CanisterRackGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereDisplaySources;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The client side of the Void Lung, the Atmospheric Engine and the vacuum pump, tank and regulator, the Vacuum Canister, the Canister Pump and the Canister Rack. */
public final class PressureClient {
    private PressureClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureBlocks.VOID_LUNG_ENTITY, LungGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.ATMOSPHERIC_ENGINE_ENTITY, EngineGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VOID_LUNG_ENTITY, lung -> new Gauge(lung, VoidLungBlock.VU, true));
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
        tank(PressureBlocks.VACUUM_TANK_ENTITY);
        tank(PressureBlocks.CREATIVE_VACUUM_TANK_ENTITY);
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_REGULATOR_ENTITY, RegulatorGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_REGULATOR_ENTITY, RegulatorGauge::new);
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_REGULATOR_ENTITY, RegulatorValue::new);
        BlockEntityRendererRegistry.register(PressureBlocks.VACUUM_REGULATOR_ENTITY, context -> new VacuumRegulatorRenderer());
        VacuumRegulatorRenderer.init();
        ElsewhereDisplaySources.VACUUM.attachRender = new SingleLineDisplaySourceRender();
        ElsewhereDisplaySources.DEPTH.attachRender = new SingleLineDisplaySourceRender();
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_LINE_ENTITY, LineGoggles::new);
        BlockEntityRendererRegistry.register(PressureBlocks.VACUUM_LINE_ENTITY, context -> new VacuumLineRenderer());
        BlockEntityBehaviour.addClient(PressureBlocks.VACUUM_CANISTER_ENTITY, CanisterGoggles::new);
        RangeSelectItemModelProperties.ID_MAPPER.put(CanisterFill.ID, CanisterFill.MAP_CODEC);
        BlockEntityBehaviour.addClient(PressureBlocks.CANISTER_PUMP_ENTITY, CanisterPumpGoggles::new);
        BlockEntityBehaviour.addClient(PressureBlocks.CANISTER_PUMP_ENTITY, CanisterPumpHood::new);
        CanisterPumpRenderer.init();
        BlockEntityRendererRegistry.register(PressureBlocks.CANISTER_PUMP_ENTITY, context -> new CanisterPumpRenderer());
        BlockEntityBehaviour.addClient(PressureBlocks.CANISTER_RACK_ENTITY, CanisterRackGoggles::new);
        FootValveRenderer.init();
        BlockEntityBehaviour.addClient(PressureBlocks.FOOT_VALVE_ENTITY, FootValveGoggles::new);
        BlockEntityRendererRegistry.register(PressureBlocks.FOOT_VALVE_ENTITY, context -> new FootValveRenderer());
    }

    private static <T extends VacuumTankBlockEntity> void tank(BlockEntityType<T> type) {
        BlockEntityBehaviour.addClient(type, TankGoggles::new);
        BlockEntityBehaviour.addClient(type, tank -> new Gauge(tank, VacuumTankBlock.VU, true));
        BlockEntityRendererProvider<VacuumTankBlockEntity, GaugeRenderer.State> renderer = VacuumTankRenderer::new;
        BlockEntityRendererRegistry.register(type, renderer);
    }
}
