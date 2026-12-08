package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.bee.BeeVariant;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Added to bee render states: which bee it is, and its glow texture (set with its texture). */
public interface VariantBeeState {
    BeeVariant sticky$variant();

    void sticky$setVariant(BeeVariant variant);

    @Nullable Identifier sticky$glow();

    void sticky$setGlow(@Nullable Identifier glow);
}
