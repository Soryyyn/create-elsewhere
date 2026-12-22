package io.github.soryyyn.elsewhere.drift;

import net.minecraft.world.level.block.TransparentBlock;

/**
 * Looks solid, but everything flies through it and keeps its speed ({@link UnstableMatterDrift}). Transparent only for the light:
 * it lets it through, darkens no corners, and touching blocks have no faces between them.
 */
public class BlockOfUnstableMatter extends TransparentBlock {
    public BlockOfUnstableMatter(Properties properties) {
        super(properties);
    }
}
