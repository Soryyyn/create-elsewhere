package io.github.soryyyn.sticky.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.soryyyn.sticky.client.HoneyLook;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sticky things look like honey: recolours the sprites the Honey Look pack names, before their mipmaps exist. */
@Mixin(SpriteContents.class)
public abstract class SpriteContentsHoneyLookMixin {
    @Shadow
    @Final
    private Identifier name;
    @Shadow
    @Final
    private NativeImage originalImage;

    @Inject(method = "<init>(Lnet/minecraft/resources/Identifier;"
        + "Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;"
        + "Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V", at = @At("TAIL"))
    private void createSticky$honeyLook(CallbackInfo ci) {
        HoneyLook.recolor(name, originalImage);
    }
}
