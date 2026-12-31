package io.github.soryyyn.elsewhere.gametest.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.gametest.SlowLoad;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
abstract class SlowLoadMixin {
    @ModifyReturnValue(method = "hasRenderedAllSections", at = @At("RETURN"))
    private boolean elsewhere$neverDone(boolean done) {
        return done && !SlowLoad.on;
    }
}
