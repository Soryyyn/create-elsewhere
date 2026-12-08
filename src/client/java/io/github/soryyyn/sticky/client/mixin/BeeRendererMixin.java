package io.github.soryyyn.sticky.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.client.BeeVariantTextures;
import io.github.soryyyn.sticky.client.VariantBeeState;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.bee.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Variant bees get their own textures (and the glow drawn by BeeGlowLayer). */
@Mixin(BeeRenderer.class)
public class BeeRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/bee/Bee;"
        + "Lnet/minecraft/client/renderer/entity/state/BeeRenderState;F)V", at = @At("TAIL"))
    private void sticky$variant(Bee bee, BeeRenderState state, float partialTick, CallbackInfo ci) {
        ((VariantBeeState) state).sticky$setVariant(Bees.variant(bee));
    }

    @ModifyReturnValue(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/BeeRenderState;)"
        + "Lnet/minecraft/resources/Identifier;", at = @At("RETURN"))
    private Identifier sticky$variantTexture(Identifier texture, BeeRenderState state) {
        BeeVariantTextures.Textures textures = BeeVariantTextures.get(texture, ((VariantBeeState) state).sticky$variant());
        ((VariantBeeState) state).sticky$setGlow(textures.glow());
        return textures.texture();
    }
}
