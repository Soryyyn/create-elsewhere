package io.github.soryyyn.elsewhere.gullet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;

/** Places the front of a Gloam Gullet one block nearer to the player, so that the block they target is its middle. */
public class GulletPlaceContext extends BlockPlaceContext {
    public GulletPlaceContext(BlockPlaceContext targeted) {
        super(targeted);
    }

    @Override
    public BlockPos getClickedPos() {
        return super.getClickedPos().relative(getHorizontalDirection().getOpposite());
    }
}
