package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableCopyTextures;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderState;
import io.github.soryyyn.elsewhere.client.lost.DollLook;
import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import io.github.soryyyn.elsewhere.lost.Likeness;
import io.github.soryyyn.elsewhere.lost.Restless;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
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
 * unstable copies are drawn as their mob's shape in Unstable Matter: the model with the see-through Unstable Matter texture
 * ({@link UnstableCopyTextures}, the Unstable Matter tile repeated to the size of the mob's own texture) in place of the mob's own,
 * and none of its layers (armour, held items, wool).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererUnstableMatterMixin {
    @Shadow
    public abstract Identifier getTextureLocation(LivingEntityRenderState state);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void create_elsewhere$extractUnstableMatter(LivingEntity entity, LivingEntityRenderState state, float partialTicks,
        CallbackInfo ci) {
        ((UnstableMatterRenderState) state).create_elsewhere$setUnstableMatter(Cloning.isCopy(entity) || Restless.isDown(entity));
        DollLook.set((FabricRenderState) state, Likeness.is(entity));
        if (Restless.isDown(entity)) {
            float down = entity.level().getGameTime() - entity.getAttached(Restless.FELL) + partialTicks;
            state.deathTime = Math.max(0.01f, Math.min(Math.min(down * 3, (Restless.DOWN - down) * 2), 20) + 1);
            state.hasRedOverlay = false;
        }
    }

    @ModifyReturnValue(method = "getModelTint", at = @At("RETURN"))
    private int create_elsewhere$dollTint(int tint, @Local(argsOnly = true) LivingEntityRenderState state) {
        return DollLook.body((FabricRenderState) state, tint);
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$unstableMatterRenderType(LivingEntityRenderState state, boolean isBodyVisible,
        boolean forceTransparent, boolean appearGlowing, CallbackInfoReturnable<RenderType> cir) {
        if (((UnstableMatterRenderState) state).create_elsewhere$unstableMatter() && (isBodyVisible || forceTransparent))
            cir.setReturnValue(RenderTypes.entityTranslucent(UnstableCopyTextures.get(getTextureLocation(state))));
    }

    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$noUnstableMatterLayers(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (((UnstableMatterRenderState) state).create_elsewhere$unstableMatter())
            cir.setReturnValue(false);
    }
}
