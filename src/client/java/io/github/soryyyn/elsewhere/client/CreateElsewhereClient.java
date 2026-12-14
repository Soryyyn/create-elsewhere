package io.github.soryyyn.elsewhere.client;

import io.github.soryyyn.elsewhere.client.buzzer.BuzzerScreen;
import io.github.soryyyn.elsewhere.buzzer.BuzzerNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.client.droneport.DroneportTooltipBehaviour;
import com.zurrtum.create.client.AllFluidConfigs;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import net.minecraft.util.ARGB;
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
        // Wax Drones buzz as they fly (vanilla's buzz follows motion they don't have)
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof io.github.soryyyn.elsewhere.flight.WaxDrone drone)
                WaxDroneSound.start(drone);
        });
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.WAX_SPLAT,
            io.github.soryyyn.elsewhere.client.particle.WaxSplatParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.WAX_STAIN,
            io.github.soryyyn.elsewhere.client.particle.WaxStainParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.WAX_BIT,
            io.github.soryyyn.elsewhere.client.particle.WaxBitParticle.Provider::new);
        ElsewhereTooltips.register();
        // hold W over the mod's items
        com.zurrtum.create.client.ponder.foundation.PonderIndex.addPlugin(
            new io.github.soryyyn.elsewhere.client.ponder.ElsewherePonderPlugin());
        ClientPlayNetworking.registerGlobalReceiver(BuzzerNetwork.State.TYPE,
            (state, context) -> BuzzerScreen.receive(state));
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.DRONEPORT, DroneportTooltipBehaviour::new);
        net.minecraft.client.gui.screens.MenuScreens.register(io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes.DRONEPORT,
            io.github.soryyyn.elsewhere.client.droneport.DroneportScreen::new);
        // Molten Wax: the same honey textures recoloured creamy
        AllFluidConfigs.model(ElsewhereFluids.MOLTEN_WAX);
        net.minecraft.client.renderer.block.FluidModel.Unbaked wax = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_still_molten_wax")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_flow_molten_wax")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == ElsewhereFluids.MOLTEN_WAX || fluid == ElsewhereFluids.FLOWING_MOLTEN_WAX ? wax : model);
        AllFluidConfigs.fog(ElsewhereFluids.MOLTEN_WAX, ARGB.vector3fFromRGB24(0xF0D9A0), () -> 1 / 8f);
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
        AllFluidConfigs.fog(ElsewhereFluids.GLOAM, ARGB.vector3fFromRGB24(0x151026), () -> 1 / 8f);
        // Gel Cubes: drawn in code, with their fluid inside (items/gel_cube.json)
        net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(
            io.github.soryyyn.elsewhere.client.gloam.GelCubeRenderer.ID,
            io.github.soryyyn.elsewhere.client.gloam.GelCubeRenderer.Unbaked.MAP_CODEC);
        // Cloning: sampled mobs marked for syringe holders; the Cloning Chamber's gloam, its shaft, its goggles
        io.github.soryyyn.elsewhere.client.gloam.SampledMarks.register();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            ElsewhereBlockEntityTypes.CLONING_CHAMBER, io.github.soryyyn.elsewhere.client.gloam.CloningChamberRenderer::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.CLONING_CHAMBER,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.CLONING_CHAMBER,
            io.github.soryyyn.elsewhere.client.gloam.CloningChamberTooltipBehaviour::new);
        // the Droneport's hatch, pad and spring, the drone docked on the pad and the wax, seen through its windows
        io.github.soryyyn.elsewhere.client.droneport.DroneportRenderer.init();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(ElsewhereBlockEntityTypes.DRONEPORT,
            io.github.soryyyn.elsewhere.client.droneport.DroneportRenderer::new);
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.elsewhere.CreateElsewhere.asResource("drone_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> WaxDroneTextures.clear());
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.elsewhere.CreateElsewhere.asResource("gloam_copy_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                    io.github.soryyyn.elsewhere.client.gloam.GloamCopyTextures.clear());
        EntityRenderers.register(ElsewhereEntityTypes.WAX_DRONE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new WaxDroneRenderer(context));
    }
}
