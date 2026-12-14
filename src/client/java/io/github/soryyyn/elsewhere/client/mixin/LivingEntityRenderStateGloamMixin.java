package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.gloam.GloamRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateGloamMixin implements GloamRenderState {
    @Unique
    private boolean create_elsewhere$gloam;

    @Override
    public boolean create_elsewhere$gloam() {
        return create_elsewhere$gloam;
    }

    @Override
    public void create_elsewhere$setGloam(boolean gloam) {
        create_elsewhere$gloam = gloam;
    }
}
