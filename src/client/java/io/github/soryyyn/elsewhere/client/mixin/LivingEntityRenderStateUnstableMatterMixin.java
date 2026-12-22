package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateUnstableMatterMixin implements UnstableMatterRenderState {
    @Unique
    private boolean create_elsewhere$unstableMatter;

    @Override
    public boolean create_elsewhere$unstableMatter() {
        return create_elsewhere$unstableMatter;
    }

    @Override
    public void create_elsewhere$setUnstableMatter(boolean unstableMatter) {
        create_elsewhere$unstableMatter = unstableMatter;
    }
}
