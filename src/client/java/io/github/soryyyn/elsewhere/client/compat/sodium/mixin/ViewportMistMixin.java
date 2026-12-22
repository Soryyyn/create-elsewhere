package io.github.soryyyn.elsewhere.client.compat.sodium.mixin;

import io.github.soryyyn.elsewhere.client.compat.sodium.SodiumMistFrustum;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.render.viewport.frustum.Frustum;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sodium picks the chunks it draws itself, so it has to be told what the mist hides too. In a mixin config of its own that is
 * not required: if Sodium changes, it draws what is behind the mist as well.
 */
@Pseudo
@Mixin(value = Viewport.class, remap = false)
public abstract class ViewportMistMixin {
    @Shadow
    @Final
    @Mutable
    private Frustum frustum;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void create_elsewhere$seeToTheMist(Frustum seen, Vector3d eye, CallbackInfo ci) {
        VoidMist.Sight sight = VoidMist.sightFrom(new Vec3(eye.x, eye.y, eye.z));
        if (Double.isFinite(sight.low()) || Double.isFinite(sight.high()))
            frustum = new SodiumMistFrustum(seen, new VoidMist.Sight(sight.low() - eye.y, sight.high() - eye.y));
    }
}
