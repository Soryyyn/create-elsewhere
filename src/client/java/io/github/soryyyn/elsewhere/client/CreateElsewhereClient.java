package io.github.soryyyn.elsewhere.client;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.AllFluidConfigs;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import io.github.soryyyn.elsewhere.client.depths.VoidSky;
import io.github.soryyyn.elsewhere.client.depths.weather.WeatherSky;
import io.github.soryyyn.elsewhere.client.depths.weather.Bursts;
import io.github.soryyyn.elsewhere.client.depths.weather.CometRenderer;
import io.github.soryyyn.elsewhere.client.depths.weather.WeatherView;
import io.github.soryyyn.elsewhere.client.depths.life.DrifterRenderer;
import io.github.soryyyn.elsewhere.client.depths.life.SmallLife;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.client.lost.DomeRenderer;
import io.github.soryyyn.elsewhere.client.lost.GravityRenderer;
import io.github.soryyyn.elsewhere.client.lost.LostMachineParts;
import io.github.soryyyn.elsewhere.client.depths.pressure.PressureClient;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.MachinesClient;
import io.github.soryyyn.elsewhere.client.particle.CometShardParticle;
import io.github.soryyyn.elsewhere.client.particle.CometTrailParticle;
import io.github.soryyyn.elsewhere.client.particle.ChipParticle;
import io.github.soryyyn.elsewhere.client.particle.FrostGlintParticle;
import io.github.soryyyn.elsewhere.client.particle.VoidMoteParticle;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class CreateElsewhereClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.UNSTABLE_MATTER_BIT,
            io.github.soryyyn.elsewhere.client.particle.UnstableMatterBitParticle.Provider::new);
        ElsewhereTooltips.register();
        // hold W over the mod's items
        com.zurrtum.create.client.ponder.foundation.PonderIndex.addPlugin(
            new io.github.soryyyn.elsewhere.client.ponder.ElsewherePonderPlugin());
        AllFluidConfigs.model(ElsewhereFluids.UNSTABLE_MATTER);
        net.minecraft.client.renderer.block.FluidModel.Unbaked unstableMatter = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create_elsewhere", "block/unstable_matter_still")),
            new net.minecraft.client.resources.model.sprite.Material(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("create_elsewhere", "block/unstable_matter_flow")),
            null, null);
        AllFluidConfigs.MODEL.replaceAll((fluid, model) ->
            fluid == ElsewhereFluids.UNSTABLE_MATTER || fluid == ElsewhereFluids.FLOWING_UNSTABLE_MATTER ? unstableMatter : model);
        // it falls upward: drawn hanging from the top of its block
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(ElsewhereFluids.UNSTABLE_MATTER,
            ElsewhereFluids.FLOWING_UNSTABLE_MATTER, unstableMatter, new io.github.soryyyn.elsewhere.client.fluid.UnstableMatterFluidRenderHandler());
        net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.ID_MAPPER.put(
            io.github.soryyyn.elsewhere.client.unstablematter.SyringeFill.ID,
            io.github.soryyyn.elsewhere.client.unstablematter.SyringeFill.MAP_CODEC);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(
            ElsewhereBlockEntityTypes.CLONING_CHAMBER, io.github.soryyyn.elsewhere.client.unstablematter.CloningChamberRenderer::new);
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.CLONING_CHAMBER,
            io.github.soryyyn.elsewhere.client.unstablematter.CloningChamberTooltipBehaviour::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.UNSTABLE_MATTER_RISE,
            io.github.soryyyn.elsewhere.client.particle.UnstableMatterRiseParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.UNSTABLE_MATTER_DRIP,
            io.github.soryyyn.elsewhere.client.particle.UnstableMatterDripParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.UNSTABLE_MATTER_ARC,
            io.github.soryyyn.elsewhere.client.particle.UnstableMatterArcParticle.Provider::new);
        UnstableMatterRenderTypes.init();
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(io.github.soryyyn.elsewhere.CreateElsewhere.asResource("unstable_copy_textures"),
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                    io.github.soryyyn.elsewhere.client.unstablematter.UnstableCopyTextures.clear());
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes.UNSTABLE_MATTER_MOTE,
            io.github.soryyyn.elsewhere.client.particle.UnstableMatterMoteParticle.Provider::new);
        io.github.soryyyn.elsewhere.client.drift.UnstableMatterView.register();
        VoidSky.init();
        WeatherSky.init();
        LostMachineParts.register();
        PressureClient.register();
        MachinesClient.register();
        DomeRenderer.register();
        VoidMist.init();
        WeatherView.register();
        EntityRenderers.register(ElsewhereEntityTypes.COMET, CometRenderer::new);
        GravityRenderer.register();
        DrifterRenderer.register();
        SmallLife.register();
        ParticleProviderRegistry.getInstance().register(DepthsParticles.VOID_MOTE, VoidMoteParticle.Provider::new);
        ParticleProviderRegistry.getInstance().register(DepthsParticles.FROST_GLINT, FrostGlintParticle.Provider::new);
        ParticleProviderRegistry.getInstance().register(DepthsParticles.WIND_CHIP, ChipParticle.Wind::new);
        ParticleProviderRegistry.getInstance().register(DepthsParticles.COMET_DUST, ChipParticle.CometDust::new);
        ParticleProviderRegistry.getInstance().register(DepthsParticles.COMET_TRAIL, CometTrailParticle.Provider::new);
        ParticleProviderRegistry.getInstance().register(DepthsParticles.COMET_BURST, (colour, level, x, y, z, size, ya, za, random) -> {
            Bursts.start(level, new Vec3(x, y, z), CometTrailParticle.rgb(colour) & 0xFFFFFF, (float) size);
            return null;
        });
        ParticleProviderRegistry.getInstance().register(DepthsParticles.COMET_SHARD, new CometShardParticle.Provider());
    }
}
