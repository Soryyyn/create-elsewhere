package io.github.soryyyn.elsewhere.gullet;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public class GloamGulletItem extends BlockItem {
    public GloamGulletItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        return new GulletPlaceContext(context);
    }
}
