package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.ooze.OozeRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateOozeMixin implements OozeRenderState {
    @Unique
    private boolean create_elsewhere$ooze;

    @Override
    public boolean create_elsewhere$ooze() {
        return create_elsewhere$ooze;
    }

    @Override
    public void create_elsewhere$setOoze(boolean ooze) {
        create_elsewhere$ooze = ooze;
    }
}
