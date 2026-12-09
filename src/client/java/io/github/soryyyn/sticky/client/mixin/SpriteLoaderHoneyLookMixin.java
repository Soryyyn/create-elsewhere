package io.github.soryyyn.sticky.client.mixin;

import io.github.soryyyn.sticky.client.HoneyLook;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reads the Honey Look pack's list before an atlas loads its sprites (none when the pack is off). */
@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderHoneyLookMixin {
    @Inject(method = "loadAndStitch", at = @At("HEAD"))
    private void createSticky$honeyLook(ResourceManager resources, Identifier atlas, int mipLevel, Executor executor,
                                        Set<MetadataSectionType<?>> metadata,
                                        CallbackInfoReturnable<CompletableFuture<SpriteLoader.Preparations>> cir) {
        HoneyLook.load(resources);
    }
}
