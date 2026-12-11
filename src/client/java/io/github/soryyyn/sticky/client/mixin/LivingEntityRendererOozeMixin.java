package io.github.soryyyn.sticky.client.mixin;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.client.ooze.OozeLook;
import io.github.soryyyn.sticky.client.ooze.OozeRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ooze copies are drawn as their mob's shape in ooze: the model with the see-through ooze texture
 * ({@code textures/entity/ooze_copy.png}) in place of the mob's own, and none of its layers (armour, held items, wool).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererOozeMixin {
    @Unique
    private static final Identifier OOZE_TEXTURE = CreateSticky.asResource("textures/entity/ooze_copy.png");

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void create_sticky$extractOoze(LivingEntity entity, LivingEntityRenderState state, float partialTicks,
        CallbackInfo ci) {
        ((OozeRenderState) state).create_sticky$setOoze(OozeLook.ooze(entity));
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void create_sticky$oozeRenderType(LivingEntityRenderState state, boolean isBodyVisible,
        boolean forceTransparent, boolean appearGlowing, CallbackInfoReturnable<RenderType> cir) {
        if (((OozeRenderState) state).create_sticky$ooze() && (isBodyVisible || forceTransparent))
            cir.setReturnValue(RenderTypes.entityTranslucent(OOZE_TEXTURE));
    }

    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private void create_sticky$noOozeLayers(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (((OozeRenderState) state).create_sticky$ooze())
            cir.setReturnValue(false);
    }
}
