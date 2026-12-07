package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.client.link.HiveLinkScreen;
import io.github.soryyyn.sticky.link.HiveLinkNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.client.hive.HiveTooltipBehaviour;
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
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.MECHANICAL_HIVE, HiveTooltipBehaviour::new);
        EntityRenderers.register(StickyEntityTypes.COURIER_BEE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new CourierBeeRenderer(context));
    }
}
