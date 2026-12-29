package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever rides in a train that floats up at an Unstable Station floats up with it, and drops with it ({@link PassageView}). */
@Mixin(Camera.class)
public abstract class CameraPassageMixin {
    @Shadow
    private @Nullable Entity entity;
    @Shadow
    private Vec3 position;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void create_elsewhere$floatWithTheTrain(float partialTicks, CallbackInfo ci) {
        double up = entity == null ? 0 : PassageView.lift(entity, partialTicks);
        if (up != 0)
            setPosition(position.add(0, up, 0));
    }
}
