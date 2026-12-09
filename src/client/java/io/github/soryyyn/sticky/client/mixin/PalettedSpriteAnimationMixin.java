package io.github.soryyyn.sticky.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.sources.LazyLoadedImage;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Molten Wax is honey recoloured as the atlas loads (paletted_permutations), but that source makes one still frame
 * of the whole image, so Create's animated honey_flow would show as one tall squashed frame. For our recoloured sprites
 * ({@code ..._molten_wax}, {@code ..._liquid_magma}, {@code ..._liquid_slime}), keep the animation of the texture they come from.
 */
@Mixin(targets = "net.minecraft.client.renderer.texture.atlas.sources.PalettedPermutations$PalettedSpriteSupplier")
public abstract class PalettedSpriteAnimationMixin {
    @Shadow
    @Final
    private LazyLoadedImage baseImage;

    @Redirect(method = "get", at = @At(value = "NEW", target = "(Lnet/minecraft/resources/Identifier;"
        + "Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;)"
        + "Lnet/minecraft/client/renderer/texture/SpriteContents;"))
    private SpriteContents createSticky$keepAnimation(Identifier id, FrameSize size, NativeImage image) {
        if (id.getPath().endsWith("_molten_wax") || id.getPath().endsWith("_liquid_magma")
            || id.getPath().endsWith("_liquid_slime")) {
            try {
                Optional<AnimationMetadataSection> animation = ((LazyLoadedImageAccessor) baseImage).createSticky$resource()
                    .metadata().getSection(AnimationMetadataSection.TYPE);
                if (animation.isPresent())
                    return new SpriteContents(id, animation.get().calculateFrameSize(image.getWidth(), image.getHeight()),
                        image, animation, List.of(), Optional.empty());
            } catch (IOException ignored) {
                // no metadata: one still frame, as vanilla does
            }
        }
        return new SpriteContents(id, size, image);
    }

}
