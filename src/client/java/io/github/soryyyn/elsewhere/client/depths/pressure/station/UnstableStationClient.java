package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.AllScheduleRenders;
import com.zurrtum.create.client.content.trains.station.StationRenderer;
import com.zurrtum.create.content.trains.station.GlobalStation;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.station.TeleportInstruction;
import io.github.soryyyn.elsewhere.depths.pressure.station.UnstableStationsPayload;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.GlobalPos;

/** The client side of the Unstable Station. */
public final class UnstableStationClient {
    private static Set<GlobalPos> places = Set.of();

    private UnstableStationClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.UNSTABLE_STATION_ENTITY, UnstableStationGoggles::new);
        BlockEntityRendererProvider<StationBlockEntity, StationRenderer.StationRenderState> renderer = UnstableStationRenderer::new;
        BlockEntityRendererRegistry.register(PressureMachines.UNSTABLE_STATION_ENTITY, renderer);
        AllScheduleRenders.ALL.put(TeleportInstruction.ID, new TeleportInstructionRender());
        ClientPlayNetworking.registerGlobalReceiver(UnstableStationsPayload.TYPE, (stations, context) -> places = Set.copyOf(stations.places()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> places = Set.of());
        PassageView.register();
    }

    /** Whether that is an unstable one. A client's station doesn't know its dimension, only its track does. */
    public static boolean isUnstable(GlobalStation station) {
        return station.blockEntityPos != null && places.contains(GlobalPos.of(station.edgeLocation.getFirst().dimension, station.blockEntityPos));
    }
}
