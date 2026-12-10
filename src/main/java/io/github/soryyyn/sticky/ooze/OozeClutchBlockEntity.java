package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.content.kinetics.transmission.SplitShaftBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The Ooze Clutch's shaft halves: the side away from the source turns at {@link OozeClutchBlock#speedFactor}. */
public class OozeClutchBlockEntity extends SplitShaftBlockEntity {
    public OozeClutchBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.OOZE_CLUTCH, pos, state);
    }

    @Override
    public float getRotationSpeedModifier(Direction face) {
        if (hasSource() && face != getSourceFacing())
            return OozeClutchBlock.speedFactor(getBlockState());
        return 1;
    }
}
