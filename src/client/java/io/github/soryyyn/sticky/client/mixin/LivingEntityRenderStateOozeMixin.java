package io.github.soryyyn.sticky.client.mixin;

import io.github.soryyyn.sticky.client.ooze.OozeRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateOozeMixin implements OozeRenderState {
    @Unique
    private boolean create_sticky$ooze;

    @Override
    public boolean create_sticky$ooze() {
        return create_sticky$ooze;
    }

    @Override
    public void create_sticky$setOoze(boolean ooze) {
        create_sticky$ooze = ooze;
    }
}
