package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.bee.BeeVariant;

/** Added to bee render states: which bee it is. */
public interface VariantBeeState {
    BeeVariant sticky$variant();

    void sticky$setVariant(BeeVariant variant);
}
