package io.github.soryyyn.sticky.client.mixin;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.client.CagedBeeSpecialRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the caged bee's item renderer type ({@code create_sticky:caged_bee} in items/caged_bee.json). */
@Mixin(SpecialModelRenderers.class)
public abstract class SpecialModelRenderersMixin {
    @Shadow
    @Final
    private static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void sticky$cagedBee(CallbackInfo ci) {
        ID_MAPPER.put(CreateSticky.asResource("caged_bee"), CagedBeeSpecialRenderer.Unbaked.MAP_CODEC);
    }
}
