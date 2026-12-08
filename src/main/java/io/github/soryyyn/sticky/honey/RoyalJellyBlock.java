package io.github.soryyyn.sticky.honey;

import net.minecraft.world.level.block.HoneyBlock;

/**
 * A block of Royal Jelly: everything a honey block does (slows you, you slide down its sides, pistons pull blocks
 * stuck to it, but not slime), only made of jelly. Pistons: see the PistonStructureResolver mixin.
 */
public class RoyalJellyBlock extends HoneyBlock {
    public RoyalJellyBlock(Properties properties) {
        super(properties);
    }
}
