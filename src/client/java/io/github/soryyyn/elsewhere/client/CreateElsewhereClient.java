package io.github.soryyyn.elsewhere.client;

import io.github.soryyyn.elsewhere.client.anchor.AnchorScreen;
import io.github.soryyyn.elsewhere.client.anchor.RiftDeliveryRenderer;
import io.github.soryyyn.elsewhere.anchor.AnchorNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.client.droneport.DroneportTooltipBehaviour;
import com.zurrtum.create.client.AllFluidConfigs;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.client.rift.GloamRiftRenderer;
import io.github.soryyyn.elsewhere.client.rift.GloamRiftTooltipBehaviour;
import io.github.soryyyn.elsewhere.client.rift.RiftEffects;
import io.github.soryyyn.elsewhere.client.rift.RiftLinkBehaviour;
import io.github.soryyyn.elsewhere.client.rift.RiftModeScrollBehaviour;
import io.github.soryyyn.elsewhere.client.ticker.DeliverToMe;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class CreateElsewhereClient implements ClientModInitializer {
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void onInitializeClient() {
        DeliverToMe.register();
        // Gloam Drones buzz as they fly (vanilla's buzz follows motion they don't have)
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof io.github.soryyyn.elsewhere.flight.GloamDrone drone)
                GloamDroneSound.start(drone);
        });
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_SPLAT,
            io.github.soryyyn.elsewhere.client.particle.GloamSplatParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_STAIN,
            io.github.soryyyn.elsewhere.client.particle.GloamStainParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_BIT,
            io.github.soryyyn.elsewhere.client.particle.GloamBitParticle.Provider::new);
        ElsewhereTooltips.register();
        // hold W over the mod's items
        com.zurrtum.create.client.ponder.foundation.PonderIndex.addPlugin(
            new io.github.soryyyn.elsewhere.client.ponder.ElsewherePonderPlugin());
        ClientPlayNetworking.registerGlobalReceiver(AnchorNetwork.State.TYPE,
            (state, context) -> AnchorScreen.receive(state));
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.DRONEPORT, DroneportTooltipBehaviour::new);
        net.minecraft.client.gui.screens.MenuScreens.register(io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes.DRONEPORT,
            io.github.soryyyn.elsewhere.client.droneport.DroneportScreen::new);
        // Gloam: its own textures (textures/block/gloam_still and _flow)
        AllFluidConfigs.model(ElsewhereFluids.GLOAM);
        net.minecraft.client.renderer.block.FluidModel.Unbaked gloam = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create_elsewhere", "block/gloam_still")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create_elsewhere", "block/gloam_flow")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == ElsewhereFluids.GLOAM || fluid == ElsewhereFluids.FLOWING_GLOAM ? gloam : model);
        // it falls upward: drawn hanging from the top of its block
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(ElsewhereFluids.GLOAM,
            ElsewhereFluids.FLOWING_GLOAM, gloam, new io.github.soryyyn.elsewhere.client.fluid.GloamFluidRenderHandler());
        // Gel Cubes: drawn in code, with their fluid inside (items/gel_cube.json)
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(
            io.github.soryyyn.elsewhere.client.gloam.GelCubeRenderer.ID,
            io.github.soryyyn.elsewhere.client.gloam.GelCubeRenderer.Unbaked.MAP_CODEC);
        // Cloning: sampled mobs marked for syringe holders; the Cloning Chamber's Gloam, its shaft, its goggles
        io.github.soryyyn.elsewhere.client.gloam.SampledMarks.register();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            ElsewhereBlockEntityTypes.CLONING_CHAMBER, io.github.soryyyn.elsewhere.client.gloam.CloningChamberRenderer::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.CLONING_CHAMBER,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.CLONING_CHAMBER,
            io.github.soryyyn.elsewhere.client.gloam.CloningChamberTooltipBehaviour::new);
        // the Abyssal Pulley: its coil and hose, its goggles, the Gloam rising from its hose
        io.github.soryyyn.elsewhere.client.abyssal.AbyssalPulleyModels.init();
        com.zurrtum.create.client.AllBlockEntityRenders.visual(ElsewhereBlockEntityTypes.ABYSSAL_PULLEY,
            io.github.soryyyn.elsewhere.client.abyssal.AbyssalPulleyRenderer::new,
            io.github.soryyyn.elsewhere.client.abyssal.AbyssalPulleyVisual::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.ABYSSAL_PULLEY,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.ABYSSAL_PULLEY,
            io.github.soryyyn.elsewhere.client.abyssal.AbyssalPulleyTooltipBehaviour::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_RISE,
            io.github.soryyyn.elsewhere.client.particle.GloamRiseParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_DRIP,
            io.github.soryyyn.elsewhere.client.particle.GloamDripParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_ARC,
            io.github.soryyyn.elsewhere.client.particle.GloamArcParticle.Provider::new);
        GloamRiftRenderer.init();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(ElsewhereBlockEntityTypes.GLOAM_RIFT,
            GloamRiftRenderer::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_RIFT, RiftLinkBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_RIFT, RiftModeScrollBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_RIFT, GloamRiftTooltipBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_RIFT, RiftEffects::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_PULL,
            io.github.soryyyn.elsewhere.client.particle.GloamPullParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_COMET,
            sprites -> new io.github.soryyyn.elsewhere.client.particle.GloamCometParticle.Provider(sprites, false));
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_JET,
            sprites -> new io.github.soryyyn.elsewhere.client.particle.GloamCometParticle.Provider(sprites, true));
        // the Droneport's hatch, pad and spring, the drone docked on the pad and the Gloam, seen through its windows
        io.github.soryyyn.elsewhere.client.droneport.DroneportRenderer.init();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(ElsewhereBlockEntityTypes.DRONEPORT,
            io.github.soryyyn.elsewhere.client.droneport.DroneportRenderer::new);
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.elsewhere.CreateElsewhere.asResource("drone_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> GloamDroneTextures.clear());
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.elsewhere.CreateElsewhere.asResource("gloam_copy_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                    io.github.soryyyn.elsewhere.client.gloam.GloamCopyTextures.clear());
        EntityRenderers.register(ElsewhereEntityTypes.RIFT_DELIVERY, RiftDeliveryRenderer::new);
        EntityRenderers.register(ElsewhereEntityTypes.GLOAM_DRONE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new GloamDroneRenderer(context));
    }
}
