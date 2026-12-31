package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.contraptions.render.ContraptionVisual;
import com.zurrtum.create.client.content.contraptions.render.OrientedContraptionVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.content.contraptions.OrientedContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same as {@link LevelExtractorPassageMixin} for a wagon's blocks where Flywheel draws them. */
@Mixin(OrientedContraptionVisual.class)
public abstract class OrientedContraptionVisualPassageMixin<T extends OrientedContraptionEntity> extends ContraptionVisual<T> {
    private OrientedContraptionVisualPassageMixin(VisualizationContext context, T entity, float partialTick) {
        super(context, entity, partialTick);
    }

    @Inject(method = "transform", at = @At("HEAD"))
    private void create_elsewhere$unseen(PoseStack poses, float partialTick, CallbackInfo ci) {
        if (PassageView.hides(entity))
            poses.last().pose().scale(0);
    }
}
