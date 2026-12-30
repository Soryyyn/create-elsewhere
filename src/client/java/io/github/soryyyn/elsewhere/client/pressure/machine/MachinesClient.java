package io.github.soryyyn.elsewhere.client.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.elsewhere.client.gui.MachinePictureRenderer;
import io.github.soryyyn.elsewhere.client.pressure.MovingParts;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;

/** The client side of the Condenser and the Destabilizer. */
public final class MachinesClient {
    private MachinesClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.CONDENSER_ENTITY, CondenserGoggles::new);
        CondenserModel.init();
        BlockEntityBehaviour.addClient(PressureMachines.DESTABILIZER_ENTITY, DestabilizerGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.DESTABILIZER_ENTITY, DestabilizerHood::new);
        MovingParts.register(PressureMachines.DESTABILIZER_ENTITY, new DestabilizerParts());
        PictureInPictureRendererRegistry.register(context -> new MachinePictureRenderer());
    }
}
