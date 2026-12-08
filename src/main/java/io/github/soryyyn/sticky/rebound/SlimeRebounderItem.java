package io.github.soryyyn.sticky.rebound;

import com.zurrtum.create.content.logistics.depot.EjectorItem;
import net.minecraft.world.level.block.Block;

/** Create's ejector item, so sneak-clicking picks the target before placing. */
public class SlimeRebounderItem extends EjectorItem {
    public SlimeRebounderItem(Block block, Properties properties) {
        super(block, properties);
    }
}
