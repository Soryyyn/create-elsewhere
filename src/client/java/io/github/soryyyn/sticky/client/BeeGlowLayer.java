package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.bee.BeeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** What glows on a variant bee (its eyes' shine), drawn full bright like a spider's eyes. */
public class BeeGlowLayer extends RenderLayer<BeeRenderState, BeeModel> {
    public BeeGlowLayer(RenderLayerParent<BeeRenderState, BeeModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, BeeRenderState state,
        float yRot, float xRot) {
        Identifier glow = ((VariantBeeState) state).sticky$glow();
        if (glow == null || state.isInvisible)
            return;
        collector.order(1).submitModel(getParentModel(), state, poseStack, RenderTypes.eyes(glow), lightCoords,
            OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
}
