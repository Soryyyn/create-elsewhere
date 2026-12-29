package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zurrtum.create.client.content.contraptions.render.OrientedContraptionVisual;
import com.zurrtum.create.client.content.trains.entity.CarriageContraptionVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same as {@link EntityRenderDispatcherPassageMixin} for a wagon's bogeys where Flywheel draws them. */
@Mixin(CarriageContraptionVisual.class)
public abstract class CarriageContraptionVisualPassageMixin extends OrientedContraptionVisual<CarriageContraptionEntity> {
    private CarriageContraptionVisualPassageMixin(VisualizationContext context, CarriageContraptionEntity entity, float partialTick) {
        super(context, entity, partialTick);
    }

    @ModifyExpressionValue(method = "animate", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/client/content/trains/entity/CarriageContraptionVisual;getVisualPosition(F)Lorg/joml/Vector3f;"))
    private Vector3f create_elsewhere$shaken(Vector3f at, float partialTick) {
        return at.add(PassageView.shift(entity, partialTick).toVector3f());
    }

    @ModifyExpressionValue(method = "animate", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/trains/entity/CarriageContraption;isHiddenInPortal(I)Z"))
    private boolean create_elsewhere$unseen(boolean hidden) {
        return hidden || PassageView.hides(entity);
    }
}
