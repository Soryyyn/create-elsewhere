package io.github.soryyyn.elsewhere.client.depths.pressure.imploder;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.gui.ScreenOpener;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.ImploderBlock;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** The client side of the Imploder. */
public final class ImploderClient {
    private ImploderClient() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(PressureMachines.IMPLODER_ENTITY, ImploderGoggles::new);
        BlockEntityBehaviour.addClient(PressureMachines.IMPLODER_ENTITY, ImploderAir::new);
        BlockEntityRendererRegistry.register(PressureMachines.IMPLODER_ENTITY, ImploderRenderer::new);
        ImploderBlock.naming = imploder -> ScreenOpener.open(new ImploderNameScreen(imploder));
    }
}
