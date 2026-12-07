package io.github.soryyyn.sticky.client.mixin;

import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.client.VariantBeeState;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BeeRenderState.class)
public class BeeRenderStateMixin implements VariantBeeState {
    @Unique
    private BeeVariant sticky$variant = BeeVariant.COMMON;

    @Override
    public BeeVariant sticky$variant() {
        return sticky$variant;
    }

    @Override
    public void sticky$setVariant(BeeVariant variant) {
        sticky$variant = variant;
    }
}
