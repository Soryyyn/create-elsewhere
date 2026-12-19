package io.github.soryyyn.elsewhere.client.ruins;

import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import java.util.List;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** What the Ruins need on the client. */
public final class RuinsClient {
    private RuinsClient() {
    }

    public static void register() {
        RuinsRenderTypes.init();
        BlockEntityRendererRegistry.register(RuinsBlocks.VOIDGLASS_ENTITY, VoidglassRenderer::new);
        BlockEntityRendererRegistry.register(RuinsBlocks.GLYPH_ENTITY, GlyphRenderer::new);
        BlockEntityRendererRegistry.register(RuinsBlocks.RUBBLE_ENTITY, DriftingRubbleRenderer::new);
        BlockEntityRendererRegistry.register(RuinsBlocks.UPWELL_ENTITY, UpwellRenderer::new);
        BlockColorRegistry.register(List.of(FlickerColours.growthTint(), FlickerColours.tipsTint()),
            RuinsBlocks.FLICKERTURF, RuinsBlocks.FLICKERGRASS, RuinsBlocks.TALL_FLICKERGRASS, RuinsBlocks.RISEVINE,
            RuinsBlocks.RISEVINE_PLANT);
        RuinsBlocks.SEAMLIT_FALLSTONE.forEach((accent, block) ->
            BlockColorRegistry.register(List.of(FlickerColours.always(accent.colour)), block));
        ParticleProviderRegistry.getInstance().register(ElsewhereParticleTypes.FALLSTONE_BIT,
            FallstoneBitParticle.Provider::new);
        ParticleProviderRegistry.getInstance().register(ElsewhereParticleTypes.FLICKER_MOTE,
            FlickerMoteParticle.Provider::new);
    }
}
