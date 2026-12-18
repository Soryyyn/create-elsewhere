package io.github.soryyyn.elsewhere.drift;

import net.minecraft.world.level.block.TransparentBlock;

/**
 * Looks solid, but everything flies through it and keeps its speed ({@link GloamDrift}). Transparent only for the light:
 * it lets it through, darkens no corners, and touching blocks have no faces between them.
 */
public class BlockOfGloam extends TransparentBlock {
    public BlockOfGloam(Properties properties) {
        super(properties);
    }
}
