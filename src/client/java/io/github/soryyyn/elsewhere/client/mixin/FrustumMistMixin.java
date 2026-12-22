package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.client.depths.MistFrustum;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.FrustumIntersection;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the banks of mist hide is not in view: blocks, block entities, mobs and particles past them are not drawn. */
@Mixin(Frustum.class)
abstract class FrustumMistMixin implements MistFrustum {
    @Unique
    private VoidMist.@Nullable Sight elsewhere$sight;

    @Override
    public void elsewhere$see(VoidMist.Sight sight) {
        elsewhere$sight = sight;
    }

    @Inject(method = "set", at = @At("TAIL"))
    private void elsewhere$copySight(Frustum from, CallbackInfo ci) {
        elsewhere$sight = ((FrustumMistMixin) (Object) from).elsewhere$sight;
    }

    @ModifyReturnValue(method = "cubeInFrustum(DDDDDD)I", at = @At("RETURN"))
    private int elsewhere$hideBox(int seen, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (elsewhere$sight == null)
            return seen;
        if (elsewhere$sight.isHidden(minY, maxY))
            return FrustumIntersection.OUTSIDE;
        return seen == FrustumIntersection.INSIDE && !elsewhere$sight.isWhole(minY, maxY) ? FrustumIntersection.INTERSECT : seen;
    }

    @ModifyReturnValue(method = "pointInFrustum", at = @At("RETURN"))
    private boolean elsewhere$hidePoint(boolean seen, double x, double y, double z) {
        return seen && (elsewhere$sight == null || !elsewhere$sight.isHidden(y, y));
    }
}
