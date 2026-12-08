package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.trains.entity.Train;
import io.github.soryyyn.sticky.tracks.HoneyedTracks;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A train with a bogey on honeyed track brakes down to a quarter of its top speed: checked once a tick, and applied
 * again whenever the train speeds up (navigation or a driver).
 */
@Mixin(Train.class)
public abstract class TrainHoneyMixin {
    @Unique
    private boolean create_sticky$onHoney;

    @Inject(method = "tick", at = @At("HEAD"))
    private void create_sticky$checkHoney(ServerLevel level, CallbackInfo ci) {
        Train train = (Train) (Object) this;
        create_sticky$onHoney = HoneyedTracks.onHoney(train, level.getServer());
        if (create_sticky$onHoney)
            HoneyedTracks.brake(train);
    }

    @Inject(method = "approachTargetSpeed", at = @At("RETURN"))
    private void create_sticky$stayStuck(float accelerationMod, CallbackInfo ci) {
        if (create_sticky$onHoney)
            HoneyedTracks.brake((Train) (Object) this);
    }
}
