package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.content.trains.entity.CarriageContraptionEntityRenderer;
import com.zurrtum.create.content.trains.entity.CarriageBogey;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The couplings between two wagons that shake ({@link PassageView}) hang between where the wagons are drawn. */
@Mixin(CarriageContraptionEntityRenderer.class)
public abstract class CarriageContraptionEntityRendererPassageMixin {
    @Inject(method = "extractRenderState(Lcom/zurrtum/create/content/trains/entity/CarriageContraptionEntity;"
        + "Lcom/zurrtum/create/client/content/trains/entity/CarriageContraptionEntityRenderer$CarriageContraptionState;F)V", at = @At("RETURN"))
    private void create_elsewhere$shaken(CarriageContraptionEntity wagon, CarriageContraptionEntityRenderer.CarriageContraptionState state, float partialTick, CallbackInfo ci) {
        Vec3 shift = PassageView.shift(wagon, partialTick);
        if (shift != Vec3.ZERO && wagon.getCarriage() != null)
            for (CarriageBogey bogey : wagon.getCarriage().bogeys)
                if (bogey != null)
                    bogey.couplingAnchors.replace(anchor -> anchor == null ? null : anchor.add(shift));
    }
}
