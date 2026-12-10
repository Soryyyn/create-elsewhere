package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.client.buzzer.BuzzerScreen;
import io.github.soryyyn.sticky.buzzer.BuzzerNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.client.hive.HiveTooltipBehaviour;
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
        // Honey sticks, slime bounces: sticky things look like honey (HoneyLook); on by default, can be switched off
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.registerBuiltinPack(
            io.github.soryyyn.sticky.CreateSticky.asResource("honey_look"),
            net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(io.github.soryyyn.sticky.CreateSticky.ID)
                .orElseThrow(),
            net.minecraft.network.chat.Component.translatable("pack.create_sticky.honey_look"),
            net.fabricmc.fabric.api.resource.v1.pack.PackActivationType.DEFAULT_ENABLED);
        DeliverToMe.register();
        StickyPartialModels.init();
        // Mechanical Bees buzz as they fly (vanilla's buzz follows motion they don't have)
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof io.github.soryyyn.sticky.flight.CourierBee bee)
                CourierBeeSound.start(bee);
        });
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.HONEY_SPLAT,
            io.github.soryyyn.sticky.client.particle.HoneySplatParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.HONEY_STAIN,
            io.github.soryyyn.sticky.client.particle.HoneyStainParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticleTypes.HONEY_BIT,
            io.github.soryyyn.sticky.client.particle.HoneyBitParticle.Provider::new);
        StickyTooltips.register();
        // hold W over the mod's items
        com.zurrtum.create.client.ponder.foundation.PonderIndex.addPlugin(
            new io.github.soryyyn.sticky.client.ponder.StickyPonderPlugin());
        ClientPlayNetworking.registerGlobalReceiver(BuzzerNetwork.State.TYPE,
            (state, context) -> BuzzerScreen.receive(state));
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.APIARY, HiveTooltipBehaviour::new);
        // Magma Burner: its filter and mode on its sides, goggles, and the cube in its cage
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.MAGMA_BURNER, burner ->
            new com.zurrtum.create.client.foundation.blockEntity.behaviour.filtering.FilteringBehaviour<>(burner,
                io.github.soryyyn.sticky.client.magma.MagmaBurnerSlots.filter()));
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.MAGMA_BURNER,
            io.github.soryyyn.sticky.client.magma.MagmaBurnerModeBehaviour::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.MAGMA_BURNER,
            io.github.soryyyn.sticky.client.magma.MagmaBurnerTooltipBehaviour::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.MAGMA_BURNER, io.github.soryyyn.sticky.client.magma.MagmaBurnerRenderer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.HEAT_PIPE,
            io.github.soryyyn.sticky.client.heat.HeatPipeTooltipBehaviour::new);
        net.minecraft.client.gui.screens.MenuScreens.register(io.github.soryyyn.sticky.registry.StickyMenuTypes.APIARY,
            io.github.soryyyn.sticky.client.hive.ApiaryScreen::new);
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
        // Liquid Magma: the honey textures recoloured to glowing magma
        AllFluidConfigs.model(StickyFluids.LIQUID_MAGMA);
        net.minecraft.client.renderer.block.FluidModel.Unbaked magma = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_still_liquid_magma")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_flow_liquid_magma")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == StickyFluids.LIQUID_MAGMA || fluid == StickyFluids.FLOWING_LIQUID_MAGMA ? magma : model);
        AllFluidConfigs.fog(StickyFluids.LIQUID_MAGMA, ARGB.vector3fFromRGB24(0xB8360F), () -> 1 / 8f);
        // Liquid Slime: the honey textures recoloured slime green
        AllFluidConfigs.model(StickyFluids.LIQUID_SLIME);
        net.minecraft.client.renderer.block.FluidModel.Unbaked slime = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_still_liquid_slime")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_flow_liquid_slime")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == StickyFluids.LIQUID_SLIME || fluid == StickyFluids.FLOWING_LIQUID_SLIME ? slime : model);
        AllFluidConfigs.fog(StickyFluids.LIQUID_SLIME, ARGB.vector3fFromRGB24(0x5FA64A), () -> 1 / 8f);
        // Ooze Well: its shaft and rocking beam, and what goggles show
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.OOZE_WELL, io.github.soryyyn.sticky.client.ooze.OozeWellRenderer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.OOZE_WELL,
            io.github.soryyyn.sticky.client.ooze.OozeWellTooltipBehaviour::new);
        // Bendy Shaft: the turning shaft and cuff at each end, and the cable hanging between them
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.BENDY_COUPLING, io.github.soryyyn.sticky.client.bendy.BendyCouplingRenderer::new);
        io.github.soryyyn.sticky.client.bendy.BendyShaftPreview.register();
        io.github.soryyyn.sticky.client.charge.MiningChargePreview.register();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.DETONATION_HOOD,
            io.github.soryyyn.sticky.client.detonation.DetonationHoodRenderer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.DETONATION_HOOD,
            io.github.soryyyn.sticky.client.detonation.DetonationHoodTooltipBehaviour::new);
        io.github.soryyyn.sticky.client.bendy.BendyCouplingRenderer.init();
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.BENDY_COUPLING,
            io.github.soryyyn.sticky.client.bendy.BendyCouplingTooltipBehaviour::new);
        // Cylinder Player: the half shaft at its back
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.CYLINDER_PLAYER, io.github.soryyyn.sticky.client.wax.CylinderPlayerRenderer::new);
        // the honey inside, seen through the glass lid and the windows
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(StickyBlockEntityTypes.APIARY,
            io.github.soryyyn.sticky.client.hive.ApiaryRenderer::new);
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.sticky.CreateSticky.asResource("bee_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> MechanicalBeeTextures.clear());
        EntityRenderers.register(StickyEntityTypes.COURIER_BEE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new CourierBeeRenderer(context));
    }
}
