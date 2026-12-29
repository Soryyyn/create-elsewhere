package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.contraptions.render.ContraptionVisual;
import com.zurrtum.create.client.content.contraptions.render.OrientedContraptionVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.content.contraptions.OrientedContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same as {@link EntityRenderDispatcherPassageMixin} for a wagon's blocks where Flywheel draws them. */
@Mixin(OrientedContraptionVisual.class)
public abstract class OrientedContraptionVisualPassageMixin<T extends OrientedContraptionEntity> extends ContraptionVisual<T> {
    private OrientedContraptionVisualPassageMixin(VisualizationContext context, T entity, float partialTick) {
        super(context, entity, partialTick);
    }

    @Inject(method = "transform", at = @At("HEAD"))
    private void create_elsewhere$shaken(PoseStack poses, float partialTick, CallbackInfo ci) {
        Vec3 shift = PassageView.shift(entity, partialTick);
        poses.translate(shift.x, shift.y, shift.z);
        if (PassageView.hides(entity))
            poses.last().pose().scale(0);
    }
}
