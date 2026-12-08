package io.github.soryyyn.sticky.client.belt;

import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import io.github.soryyyn.sticky.belt.scraper.ScraperBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Belt Scraper's filter: on any side of its casing, the faces the blade doesn't point through. */
public class ScraperFilterSlot extends ValueBoxTransform.Sided {
    @Override
    public Vec3 getLocalOffset(BlockState state) {
        Direction facing = state.getValue(ScraperBlock.FACING);
        Direction side = getSide();
        // the casing's middle sits 3 pixels back from the block's, its sides 6 out
        return VecHelper.voxelSpace(
            8 - 3 * facing.getStepX() + 6.05 * side.getStepX(),
            8 - 3 * facing.getStepY() + 6.05 * side.getStepY(),
            8 - 3 * facing.getStepZ() + 6.05 * side.getStepZ());
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction direction) {
        return direction.getAxis() != state.getValue(ScraperBlock.FACING).getAxis();
    }

    @Override
    protected Vec3 getSouthLocation() {
        return Vec3.ZERO;
    }
}
