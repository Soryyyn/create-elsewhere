package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.ooze.OozeCopyTextures;
import io.github.soryyyn.elsewhere.client.ooze.OozeRenderState;
import io.github.soryyyn.elsewhere.ooze.Cloning;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ooze copies are drawn as their mob's shape in ooze: the model with the see-through ooze texture
 * ({@link OozeCopyTextures}, the ooze tile repeated to the size of the mob's own texture) in place of the mob's own,
 * and none of its layers (armour, held items, wool).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererOozeMixin {
    @Shadow
    public abstract Identifier getTextureLocation(LivingEntityRenderState state);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void create_elsewhere$extractOoze(LivingEntity entity, LivingEntityRenderState state, float partialTicks,
        CallbackInfo ci) {
        ((OozeRenderState) state).create_elsewhere$setOoze(Cloning.isCopy(entity));
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$oozeRenderType(LivingEntityRenderState state, boolean isBodyVisible,
        boolean forceTransparent, boolean appearGlowing, CallbackInfoReturnable<RenderType> cir) {
        if (((OozeRenderState) state).create_elsewhere$ooze() && (isBodyVisible || forceTransparent))
            cir.setReturnValue(RenderTypes.entityTranslucent(OozeCopyTextures.get(getTextureLocation(state))));
    }

    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noOozeLayers(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (((OozeRenderState) state).create_elsewhere$ooze())
            cir.setReturnValue(false);
    }
}
