package io.github.soryyyn.elsewhere.client.depths.pressure.voidport;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.gui.ScreenOpener;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBlock;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** The client side of the Voidport. */
public final class VoidportClient {
    private VoidportClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.VOIDPORT_ENTITY, VoidportGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.VOIDPORT_ENTITY, VoidportAir::new);
        BlockEntityRendererRegistry.register(PressureMachines.VOIDPORT_ENTITY, VoidportRenderer::new);
        VoidportBlock.naming = voidport -> ScreenOpener.open(new VoidportNameScreen(voidport));
    }
}
