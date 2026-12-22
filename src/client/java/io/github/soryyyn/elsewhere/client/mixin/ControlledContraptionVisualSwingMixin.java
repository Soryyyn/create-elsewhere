package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.contraptions.render.ContraptionVisual;
import com.zurrtum.create.client.content.contraptions.render.ControlledContraptionVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.content.contraptions.ControlledContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.SwingView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What swings on a rope tips as well. */
@Mixin(ControlledContraptionVisual.class)
public abstract class ControlledContraptionVisualSwingMixin extends ContraptionVisual<ControlledContraptionEntity> {
    private ControlledContraptionVisualSwingMixin(VisualizationContext context, ControlledContraptionEntity entity, float partialTick) {
        super(context, entity, partialTick);
    }

    @Inject(method = "transform", at = @At("TAIL"))
    private void create_elsewhere$tip(PoseStack poses, float partialTicks, CallbackInfo ci) {
        SwingView.tip(entity, poses.last(), partialTicks);
    }
}
