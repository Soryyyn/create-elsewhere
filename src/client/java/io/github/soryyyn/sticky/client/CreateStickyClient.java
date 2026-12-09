package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.client.link.HiveLinkScreen;
import io.github.soryyyn.sticky.link.HiveLinkNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.client.hive.HiveCTBehaviour;
import io.github.soryyyn.sticky.client.hive.HiveTooltipBehaviour;
import com.zurrtum.create.client.AllModels;
import com.zurrtum.create.client.AllFluidConfigs;
import io.github.soryyyn.sticky.honey.StickyFluids;
import net.minecraft.util.ARGB;
import com.zurrtum.create.client.infrastructure.model.CTModel;
import io.github.soryyyn.sticky.registry.StickyBlocks;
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
        StickyTooltips.register();
        // hold W over the mod's items
        com.zurrtum.create.client.ponder.foundation.PonderIndex.addPlugin(
            new io.github.soryyyn.sticky.client.ponder.StickyPonderPlugin());
        ClientPlayNetworking.registerGlobalReceiver(HiveLinkNetwork.State.TYPE,
            (state, context) -> HiveLinkScreen.receive(state));
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.APIARY, HiveTooltipBehaviour::new);
        // Royal Jelly: Create's honey textures recoloured as the atlas loads (assets/minecraft/atlases/blocks.json),
        // fog like Create's honey
        AllFluidConfigs.model(StickyFluids.ROYAL_JELLY);
        net.minecraft.client.renderer.block.FluidModel.Unbaked jelly = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_still_royal_jelly")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "block/honey_flow_royal_jelly")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == StickyFluids.ROYAL_JELLY || fluid == StickyFluids.FLOWING_ROYAL_JELLY ? jelly : model);
        AllFluidConfigs.fog(StickyFluids.ROYAL_JELLY, ARGB.vector3fFromRGB24(0xEBAA62), () -> 1 / 8f);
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
        // Cylinder Player: the half shaft at its back
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.CYLINDER_PLAYER, io.github.soryyyn.sticky.client.wax.CylinderPlayerRenderer::new);
        // joined hive blocks look like one hive (connected textures, like Create's fluid tanks)
        AllModels.register(StickyBlocks.APIARY, CTModel.of(new HiveCTBehaviour()));
        // the honey inside, seen through the glass lid and the windows
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(StickyBlockEntityTypes.APIARY,
            io.github.soryyyn.sticky.client.hive.ApiaryRenderer::new);
        // Pollen Duster: casing model, half shaft and propeller like Create's encased fan, goggles, pollen puffs
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            StickyBlockEntityTypes.POLLEN_DUSTER, io.github.soryyyn.sticky.client.duster.PollenDusterRenderer::new);
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.POLLEN_DUSTER,
            io.github.soryyyn.sticky.client.duster.PollenDusterTooltip::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.sticky.registry.StickyParticles.POLLEN,
            io.github.soryyyn.sticky.client.duster.PollenParticle.Provider::new);
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register(
            (type, renderer, helper, context) -> {
                if (renderer instanceof net.minecraft.client.renderer.entity.BeeRenderer bee)
                    helper.register(new BeeGlowLayer(bee));
            });
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.sticky.CreateSticky.asResource("bee_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> BeeVariantTextures.clear());
        EntityRenderers.register(StickyEntityTypes.COURIER_BEE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new CourierBeeRenderer(context));
    }
}
