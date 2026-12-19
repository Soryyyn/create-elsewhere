package io.github.soryyyn.elsewhere.client.ruins;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** What the Ruins need on the client. */
public final class RuinsClient {
    private RuinsClient() {
    }

    public static void register() {
        RuinsRenderTypes.init();
        BlockEntityRendererRegistry.register(RuinsBlocks.UPWELL_ENTITY, UpwellRenderer::new);
    }
}
