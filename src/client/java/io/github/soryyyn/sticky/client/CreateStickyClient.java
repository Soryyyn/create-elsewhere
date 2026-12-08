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
        DeliverToMe.register();
        ClientPlayNetworking.registerGlobalReceiver(HiveLinkNetwork.State.TYPE,
            (state, context) -> HiveLinkScreen.receive(state));
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.APIARY, HiveTooltipBehaviour::new);
        // Royal Jelly: textures block/royal_jelly_still and _flow, fog like Create's honey
        AllFluidConfigs.model(StickyFluids.ROYAL_JELLY);
        AllFluidConfigs.fog(StickyFluids.ROYAL_JELLY, ARGB.vector3fFromRGB24(0xEBAA62), () -> 1 / 8f);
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
        io.github.soryyyn.sticky.client.tracks.HoneyedTrackParticles.register();
        io.github.soryyyn.sticky.client.tracks.HoneyedTrackRenderer.register();
        io.github.soryyyn.sticky.client.soles.StickySolesClient.register();
        EntityRenderers.register(StickyEntityTypes.COURIER_BEE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new CourierBeeRenderer(context));
    }
}
