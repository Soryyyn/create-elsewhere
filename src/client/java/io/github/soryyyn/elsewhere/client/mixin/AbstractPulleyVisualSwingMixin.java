package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyVisual;
import com.zurrtum.create.client.flywheel.api.visual.DynamicVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.client.flywheel.lib.instance.TransformedInstance;
import com.zurrtum.create.client.flywheel.lib.visual.AbstractBlockEntityVisual;
import io.github.soryyyn.elsewhere.client.depths.SwingView;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The rope leans over to what swings on it: each piece a little further than the one above. */
@Mixin(AbstractPulleyVisual.class)
public abstract class AbstractPulleyVisualSwingMixin<T extends BlockEntity> extends AbstractBlockEntityVisual<T> {
    @Shadow private float offset;
    @Unique private Vec3 create_elsewhere$off = Vec3.ZERO;

    private AbstractPulleyVisualSwingMixin(VisualizationContext context, T blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
    }

    @Inject(method = "beginFrame", at = @At("HEAD"))
    private void create_elsewhere$whereItHangs(DynamicVisual.Context context, CallbackInfo ci) {
        create_elsewhere$off = SwingView.off(blockEntity, context.partialTick());
    }

    @WrapOperation(method = "animate", at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/flywheel/lib/instance/TransformedInstance;translate(FFF)Lcom/zurrtum/create/client/flywheel/lib/instance/TransformedInstance;"))
    private TransformedInstance create_elsewhere$lean(TransformedInstance piece, float x, float y, float z, Operation<TransformedInstance> original) {
        float share = offset < 0.5F ? 0 : -y / offset;
        return original.call(piece, x + (float) create_elsewhere$off.x * share, y, z + (float) create_elsewhere$off.z * share);
    }
}
