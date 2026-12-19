package io.github.soryyyn.elsewhere.client;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.AllBlockEntityRenders;
import com.zurrtum.create.client.AllFluidConfigs;
import com.zurrtum.create.client.content.kinetics.base.SingleAxisRotatingVisual;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour;
import io.github.soryyyn.elsewhere.client.end.CairnModel;
import io.github.soryyyn.elsewhere.client.end.CairnRenderer;
import io.github.soryyyn.elsewhere.client.end.UpwellRenderTypes;
import io.github.soryyyn.elsewhere.client.end.UpwellRenderer;
import io.github.soryyyn.elsewhere.client.gullet.GloamGulletRenderer;
import io.github.soryyyn.elsewhere.client.gullet.GloamGulletTooltipBehaviour;
import io.github.soryyyn.elsewhere.client.gullet.GulletEffects;
import io.github.soryyyn.elsewhere.client.gullet.GulletPreview;
import io.github.soryyyn.elsewhere.client.gullet.GulletScreen;
import io.github.soryyyn.elsewhere.client.siphon.GloamSiphonRenderer;
import io.github.soryyyn.elsewhere.client.siphon.GloamSiphonTooltipBehaviour;
import io.github.soryyyn.elsewhere.client.siphon.SiphonFilterSlot;
import io.github.soryyyn.elsewhere.client.siphon.SiphonScreen;
import io.github.soryyyn.elsewhere.client.tether.TetherDeliveryRenderer;
import io.github.soryyyn.elsewhere.client.tether.TetherLinksScreen;
import io.github.soryyyn.elsewhere.client.tether.TetherPoolSound;
import io.github.soryyyn.elsewhere.client.tether.TetherScreen;
import io.github.soryyyn.elsewhere.client.ticker.DeliverToMe;
import io.github.soryyyn.elsewhere.client.unmaker.UnmakerRenderer;
import io.github.soryyyn.elsewhere.client.unmaker.UnmakerTooltipBehaviour;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import io.github.soryyyn.elsewhere.tether.TetherNetwork;
import io.github.soryyyn.elsewhere.unmaker.Unmaking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class CreateElsewhereClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DeliverToMe.register();
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_BIT,
            io.github.soryyyn.elsewhere.client.particle.GloamBitParticle.Provider::new);
        ElsewhereTooltips.register();
        // hold W over the mod's items
        com.zurrtum.create.client.ponder.foundation.PonderIndex.addPlugin(
            new io.github.soryyyn.elsewhere.client.ponder.ElsewherePonderPlugin());
        ClientPlayNetworking.registerGlobalReceiver(TetherNetwork.State.TYPE,
            (state, context) -> TetherScreen.receive(state));
        ClientPlayNetworking.registerGlobalReceiver(Unmaking.Known.TYPE, (known, context) -> known.learn());
        net.minecraft.client.gui.screens.MenuScreens.register(io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes.TETHER_LINKS,
            TetherLinksScreen::new);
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
        net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.ID_MAPPER.put(
            io.github.soryyyn.elsewhere.client.gloam.SyringeFill.ID,
            io.github.soryyyn.elsewhere.client.gloam.SyringeFill.MAP_CODEC);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            ElsewhereBlockEntityTypes.CLONING_CHAMBER, io.github.soryyyn.elsewhere.client.gloam.CloningChamberRenderer::new);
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
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_DROP,
            io.github.soryyyn.elsewhere.client.particle.GloamDropParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_ARC,
            io.github.soryyyn.elsewhere.client.particle.GloamArcParticle.Provider::new);
        GloamGulletRenderer.init();
        GulletPreview.register();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(ElsewhereBlockEntityTypes.GLOAM_GULLET,
            GloamGulletRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(
            io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes.GLOAM_GULLET, GulletScreen::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_GULLET, GloamGulletTooltipBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_GULLET, GulletEffects::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(ElsewhereBlockEntityTypes.GLOAM_SIPHON,
            GloamSiphonRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(
            io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes.GLOAM_SIPHON, SiphonScreen::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_SIPHON, GloamSiphonTooltipBehaviour::new);
        SiphonFilterSlot.register();
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_PULL,
            io.github.soryyyn.elsewhere.client.particle.GloamPullParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_COMET,
            io.github.soryyyn.elsewhere.client.particle.GloamCometParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_SHED,
            io.github.soryyyn.elsewhere.client.particle.GloamShedParticle.Provider::new);
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.elsewhere.CreateElsewhere.asResource("gloam_copy_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                    io.github.soryyyn.elsewhere.client.gloam.GloamCopyTextures.clear());
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.GLOAM_MOTE,
            io.github.soryyyn.elsewhere.client.particle.GloamMoteParticle.Provider::new);
        io.github.soryyyn.elsewhere.client.drift.GloamView.register();
        EntityRenderers.register(ElsewhereEntityTypes.TETHER_DELIVERY, TetherDeliveryRenderer::new);
        TetherPoolSound.register();
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.BLOOM_MOTE,
            io.github.soryyyn.elsewhere.client.particle.BloomMoteParticle.Provider::new);
        ModelLayerRegistry.registerModelLayer(CairnModel.LAYER, CairnModel::create);
        EntityRenderers.register(ElsewhereEntityTypes.CAIRN, CairnRenderer::new);
        UnmakerRenderer.init();
        AllBlockEntityRenders.normal(ElsewhereBlockEntityTypes.UNMAKER, UnmakerRenderer::new,
            SingleAxisRotatingVisual.of(UnmakerRenderer.CLAWS));
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.UNMAKER, KineticAudioBehaviour::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.UNMAKER, UnmakerTooltipBehaviour::new);
        UpwellRenderTypes.init();
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(EndBlocks.UPWELL_ENTITY,
            UpwellRenderer::new);
    }
}
