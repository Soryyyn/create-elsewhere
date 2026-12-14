package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.gloam.GloamCopyTextures;
import io.github.soryyyn.elsewhere.client.gloam.GloamRenderState;
import io.github.soryyyn.elsewhere.gloam.Cloning;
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
 * Gloam copies are drawn as their mob's shape in gloam: the model with the see-through gloam texture
 * ({@link GloamCopyTextures}, the gloam tile repeated to the size of the mob's own texture) in place of the mob's own,
 * and none of its layers (armour, held items, wool).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererGloamMixin {
    @Shadow
    public abstract Identifier getTextureLocation(LivingEntityRenderState state);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void create_elsewhere$extractGloam(LivingEntity entity, LivingEntityRenderState state, float partialTicks,
        CallbackInfo ci) {
        ((GloamRenderState) state).create_elsewhere$setGloam(Cloning.isCopy(entity));
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$gloamRenderType(LivingEntityRenderState state, boolean isBodyVisible,
        boolean forceTransparent, boolean appearGlowing, CallbackInfoReturnable<RenderType> cir) {
        if (((GloamRenderState) state).create_elsewhere$gloam() && (isBodyVisible || forceTransparent))
            cir.setReturnValue(RenderTypes.entityTranslucent(GloamCopyTextures.get(getTextureLocation(state))));
    }

    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noGloamLayers(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (((GloamRenderState) state).create_elsewhere$gloam())
            cir.setReturnValue(false);
    }
}
