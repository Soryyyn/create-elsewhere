package io.github.soryyyn.elsewhere.client.mixin;

import net.minecraft.client.renderer.texture.atlas.sources.LazyLoadedImage;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LazyLoadedImage.class)
public interface LazyLoadedImageAccessor {
    @Accessor("resource")
    Resource createElsewhere$resource();
}
