package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.elsewhere.client.depths.weather.IceAround;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every mob a Black Frost holds stands in ice ({@link IceAround}), whatever draws it. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherFrostMixin {
    @Inject(method = "submit", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void create_elsewhere$ice(EntityRenderState state, CameraRenderState camera, double x, double y, double z, PoseStack poses, SubmitNodeCollector collector, CallbackInfo ci) {
        IceAround.submit(state, poses, collector);
    }
}
