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
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Royal Jelly is honey recoloured as the atlas loads (paletted_permutations), but that source makes one still frame
 * of the whole image, so Create's animated honey_flow would show as one tall squashed frame. For our recoloured sprites
 * ({@code ..._royal_jelly}, {@code ..._molten_wax}), keep the animation of the texture they come from. The Royal Jelly block is also made
 * denser than the honey block it comes from: pale jelly let the world behind show through far more than amber honey.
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
        if (id.getPath().startsWith("block/honey_block_") && id.getPath().endsWith("_royal_jelly"))
            denser(image);
        if (id.getPath().endsWith("_royal_jelly") || id.getPath().endsWith("_molten_wax")) {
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

    /** Closes 20% of the gap between each pixel's alpha and fully opaque (honey's 129 becomes 154, 190 becomes 203). */
    private static void denser(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getPixel(x, y), alpha = ARGB.alpha(pixel);
                if (alpha > 0)
                    image.setPixel(x, y, ARGB.color(alpha + (255 - alpha) * 20 / 100, pixel));
            }
    }
}
