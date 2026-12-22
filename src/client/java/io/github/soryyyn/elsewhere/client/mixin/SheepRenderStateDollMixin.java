package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.client.lost.DollLook;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SheepRenderState.class)
public abstract class SheepRenderStateDollMixin {
    @ModifyReturnValue(method = "getWoolColor", at = @At("RETURN"))
    private int create_elsewhere$dollWool(int color) {
        return DollLook.wool((FabricRenderState) this, color);
    }
}
