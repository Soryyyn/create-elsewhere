package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.gloam.SampledMarks;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A quiet gloam-green outline on sampled mobs while the player holds a Sampling Syringe (see {@link SampledMarks}). */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererSampledMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void create_elsewhere$outlineSampled(Entity entity, EntityRenderState state, float partialTicks,
        CallbackInfo ci) {
        if (state.outlineColor == 0)
            state.outlineColor = SampledMarks.outline(entity);
    }
}
