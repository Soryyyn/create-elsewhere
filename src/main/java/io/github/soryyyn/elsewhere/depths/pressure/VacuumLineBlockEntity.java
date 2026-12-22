package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A vacuum line. Goggles on it show what the run it is part of holds; a pump keeps it frosted while it pumps. */
public class VacuumLineBlockEntity extends SmartBlockEntity {
    private long frostedUntil;

    public VacuumLineBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_LINE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    /** Frosts the pipe, or keeps it frosted, until that game time. */
    public void frost(long until) {
        frostedUntil = until;
        BlockState state = getBlockState();
        if (level == null || state.getValue(VacuumLineBlock.FROSTED))
            return;
        level.setBlock(worldPosition, state.setValue(VacuumLineBlock.FROSTED, true), Block.UPDATE_CLIENTS);
        level.scheduleTick(worldPosition, state.getBlock(), (int) (until - level.getGameTime()));
    }

    public long frostedUntil() {
        return frostedUntil;
    }
}
