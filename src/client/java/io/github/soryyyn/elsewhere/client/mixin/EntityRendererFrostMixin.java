package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.depths.weather.IceAround;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Here and not in the renderer of living things: mods draw their mobs with renderers of their own (GeckoLib), and those stand in ice too. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererFrostMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void create_elsewhere$ice(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
        IceAround.extract(entity, state, partialTicks);
    }
}
