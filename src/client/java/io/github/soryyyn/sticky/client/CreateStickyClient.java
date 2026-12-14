package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.client.buzzer.BuzzerScreen;
import io.github.soryyyn.sticky.buzzer.BuzzerNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.client.droneport.DroneportTooltipBehaviour;
import com.zurrtum.create.client.AllFluidConfigs;
import io.github.soryyyn.sticky.honey.StickyFluids;
import net.minecraft.util.ARGB;
import io.github.soryyyn.sticky.client.ticker.DeliverToMe;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class CreateStickyClient implements ClientModInitializer {
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void onInitializeClient() {
        DeliverToMe.register();
        // Wax Drones buzz as they fly (vanilla's buzz follows motion they don't have)
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof io.github.soryyyn.sticky.flight.WaxDrone drone)
                WaxDroneSound.start(drone);
        });
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.WAX_SPLAT,
            io.github.soryyyn.sticky.client.particle.WaxSplatParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.WAX_STAIN,
            io.github.soryyyn.sticky.client.particle.WaxStainParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.WAX_BIT,
            io.github.soryyyn.sticky.client.particle.WaxBitParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.GREASE_GLINT,
            io.github.soryyyn.sticky.client.particle.GlintParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.OOZE_DRIP,
            io.github.soryyyn.sticky.client.particle.OozeDripParticle.Provider::new);
        StickyTooltips.register();
        // hold W over the mod's items
        com.zurrtum.create.client.ponder.foundation.PonderIndex.addPlugin(
            new io.github.soryyyn.sticky.client.ponder.StickyPonderPlugin());
        ClientPlayNetworking.registerGlobalReceiver(BuzzerNetwork.State.TYPE,
            (state, context) -> BuzzerScreen.receive(state));
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.DRONEPORT, DroneportTooltipBehaviour::new);
        net.minecraft.client.gui.screens.MenuScreens.register(io.github.soryyyn.sticky.registry.StickyMenuTypes.DRONEPORT,
            io.github.soryyyn.sticky.client.droneport.DroneportScreen::new);
        // Molten Wax: the same honey textures recoloured creamy
        AllFluidConfigs.model(StickyFluids.MOLTEN_WAX);
        net.minecraft.client.renderer.block.FluidModel.Unbaked wax = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_still_molten_wax")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_flow_molten_wax")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == StickyFluids.MOLTEN_WAX || fluid == StickyFluids.FLOWING_MOLTEN_WAX ? wax : model);
        AllFluidConfigs.fog(StickyFluids.MOLTEN_WAX, ARGB.vector3fFromRGB24(0xF0D9A0), () -> 1 / 8f);
        // Mysterious Ooze: its own textures (textures/block/mysterious_ooze_still and _flow)
        AllFluidConfigs.model(StickyFluids.MYSTERIOUS_OOZE);
        net.minecraft.client.renderer.block.FluidModel.Unbaked ooze = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create_sticky", "block/mysterious_ooze_still")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create_sticky", "block/mysterious_ooze_flow")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == StickyFluids.MYSTERIOUS_OOZE || fluid == StickyFluids.FLOWING_MYSTERIOUS_OOZE ? ooze : model);
        AllFluidConfigs.fog(StickyFluids.MYSTERIOUS_OOZE, ARGB.vector3fFromRGB24(0x5BA755), () -> 1 / 8f);
        // Cloning: sampled mobs marked for syringe holders; the Cloning Chamber's ooze, its shaft, its goggles
        io.github.soryyyn.sticky.client.ooze.SampledMarks.register();
        // greased machines sparkle a lot more while a Grease Syringe is held
        io.github.soryyyn.sticky.client.grease.GreasedMarks.register();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.CLONING_CHAMBER, io.github.soryyyn.sticky.client.ooze.CloningChamberRenderer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.CLONING_CHAMBER,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.CLONING_CHAMBER,
            io.github.soryyyn.sticky.client.ooze.CloningChamberTooltipBehaviour::new);
        // Cylinder Player: the half shaft at its back
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.CYLINDER_PLAYER, io.github.soryyyn.sticky.client.wax.CylinderPlayerRenderer::new);
        // Slime Accumulator: the slime and press plate inside; Squeezer and Ooze Engine: their half shafts, the engine's
        // speed (scroll, like a creative motor); goggles on all three
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.SLIME_ACCUMULATOR, io.github.soryyyn.sticky.client.slimeline.SlimeAccumulatorRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.SQUEEZER, io.github.soryyyn.sticky.client.slimeline.SlimelinePartRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.OOZE_ENGINE, io.github.soryyyn.sticky.client.slimeline.SlimelinePartRenderer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.SLIME_ACCUMULATOR,
            io.github.soryyyn.sticky.client.slimeline.SlimelineGoggles.Accumulator::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.SLIMELINE_PYLON, io.github.soryyyn.sticky.client.slimeline.SlimelinePylonRenderer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.SLIMELINE_PYLON,
            io.github.soryyyn.sticky.client.slimeline.SlimelineGoggles.Pylon::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.SQUEEZER,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.SQUEEZER,
            io.github.soryyyn.sticky.client.slimeline.SlimelineGoggles.Squeezer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.OOZE_ENGINE,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.OOZE_ENGINE,
            io.github.soryyyn.sticky.client.slimeline.SlimelineGoggles.Engine::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.OOZE_ENGINE,
            engine -> new com.zurrtum.create.client.foundation.blockEntity.behaviour.scrollValue.KineticScrollValueBehaviour(
                net.minecraft.network.chat.Component.translatable("create_sticky.ooze_engine.speed"), engine,
                new com.zurrtum.create.client.content.kinetics.motor.MotorValueBox()));
        // the Droneport's hatch, pad and spring, the drone docked on the pad and the wax, seen through its windows
        io.github.soryyyn.sticky.client.droneport.DroneportRenderer.init();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(StickyBlockEntityTypes.DRONEPORT,
            io.github.soryyyn.sticky.client.droneport.DroneportRenderer::new);
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.sticky.CreateSticky.asResource("drone_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> WaxDroneTextures.clear());
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.sticky.CreateSticky.asResource("ooze_copy_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                    io.github.soryyyn.sticky.client.ooze.OozeCopyTextures.clear());
        EntityRenderers.register(StickyEntityTypes.WAX_DRONE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new WaxDroneRenderer(context));
    }
}
