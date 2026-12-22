package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.contraptions.render.ControlledContraptionEntityRenderer;
import com.zurrtum.create.content.contraptions.ControlledContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.SwingView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same as {@link ControlledContraptionVisualSwingMixin}, for what Flywheel doesn't draw. */
@Mixin(ControlledContraptionEntityRenderer.class)
public abstract class ControlledContraptionEntityRendererSwingMixin {
    @ModifyReturnValue(method = "createTransform(Lcom/zurrtum/create/content/contraptions/ControlledContraptionEntity;F)Lcom/mojang/blaze3d/vertex/PoseStack$Pose;", at = @At("RETURN"))
    private PoseStack.Pose create_elsewhere$tip(PoseStack.Pose pose, ControlledContraptionEntity entity, float partialTicks) {
        SwingView.tip(entity, pose, partialTicks);
        return pose;
    }
}
