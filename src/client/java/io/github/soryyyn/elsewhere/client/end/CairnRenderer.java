package io.github.soryyyn.elsewhere.client.end;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.end.Cairn;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** A Cairn, and the glow of its light on top. */
public class CairnRenderer extends MobRenderer<Cairn, CairnRenderState, CairnModel> {
    private static final Identifier TEXTURE = CreateElsewhere.asResource("textures/entity/cairn.png");
    private static final RenderType GLOW = RenderTypes.eyes(CreateElsewhere.asResource("textures/entity/cairn_glow.png"));

    public CairnRenderer(EntityRendererProvider.Context context) {
        super(context, new CairnModel(context.bakeLayer(CairnModel.LAYER)), 0.45F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public CairnRenderState createRenderState() {
        return new CairnRenderState();
    }

    @Override
    public void extractRenderState(Cairn cairn, CairnRenderState state, float partialTicks) {
        super.extractRenderState(cairn, state, partialTicks);
        state.lift = cairn.lift(partialTicks);
    }

    /** Its stones come apart instead of it falling over. */
    @Override
    protected float getFlipDegrees() {
        return 0;
    }

    @Override
    public Identifier getTextureLocation(CairnRenderState state) {
        return TEXTURE;
    }
}
