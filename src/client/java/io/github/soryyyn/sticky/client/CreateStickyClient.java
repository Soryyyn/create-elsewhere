package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.client.link.HiveLinkScreen;
import io.github.soryyyn.sticky.link.HiveLinkNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.client.hive.HiveCTBehaviour;
import io.github.soryyyn.sticky.client.hive.HiveTooltipBehaviour;
import com.zurrtum.create.client.AllModels;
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
        BlockEntityBehaviour.addClient(StickyBlockEntityTypes.MECHANICAL_HIVE, HiveTooltipBehaviour::new);
        // joined hive blocks look like one hive (connected textures, like Create's fluid tanks)
        AllModels.register(StickyBlocks.MECHANICAL_HIVE, CTModel.of(new HiveCTBehaviour()));
        EntityRenderers.register(StickyEntityTypes.COURIER_BEE, context -> (net.minecraft.client.renderer.entity.EntityRenderer) new CourierBeeRenderer(context));
    }
}
