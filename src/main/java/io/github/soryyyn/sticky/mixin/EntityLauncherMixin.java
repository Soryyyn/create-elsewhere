package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.logistics.depot.EntityLauncher;
import io.github.soryyyn.sticky.rebound.EjectorFlight;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks an entity a Weighted Ejector (or a Slime Rebounder) throws as in flight, for the rebounder it lands on. */
@Mixin(EntityLauncher.class)
public class EntityLauncherMixin {
    @Inject(method = "applyMotion", at = @At("TAIL"))
    private void createSticky$markThrown(Entity entity, Direction facing, CallbackInfo ci) {
        EjectorFlight.thrown(entity, (EntityLauncher) (Object) this);
    }
}
