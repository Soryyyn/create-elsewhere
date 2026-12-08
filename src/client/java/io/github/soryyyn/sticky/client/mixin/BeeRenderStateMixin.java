package io.github.soryyyn.sticky.client.mixin;

import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.client.VariantBeeState;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BeeRenderState.class)
public class BeeRenderStateMixin implements VariantBeeState {
    @Unique
    private BeeVariant sticky$variant = BeeVariant.COMMON;
    @Unique
    private @Nullable Identifier sticky$glow;

    @Override
    public @Nullable Identifier sticky$glow() {
        return sticky$glow;
    }

    @Override
    public void sticky$setGlow(@Nullable Identifier glow) {
        sticky$glow = glow;
    }

    @Override
    public BeeVariant sticky$variant() {
        return sticky$variant;
    }

    @Override
    public void sticky$setVariant(BeeVariant variant) {
        sticky$variant = variant;
    }
}
