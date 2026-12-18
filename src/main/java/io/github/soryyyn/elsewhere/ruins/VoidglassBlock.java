package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.registry.RuinsBlocks;

/** A window to stars that aren't there. Blocks next to each other are one window (VoidglassRenderer). */
public class VoidglassBlock extends DrawnBlock {
    public VoidglassBlock(Properties properties) {
        super(properties, () -> RuinsBlocks.VOIDGLASS_ENTITY);
    }
}
