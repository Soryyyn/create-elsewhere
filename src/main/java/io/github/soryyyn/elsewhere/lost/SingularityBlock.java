package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Funnels and chutes take out of it what it swallowed. */
public class SingularityBlock extends LostMachineBlock<SingularityBlockEntity> implements ItemInventoryProvider<SingularityBlockEntity> {
    public SingularityBlock(Properties properties) {
        super(SingularityBlockEntity.class, () -> LostMachines.SINGULARITY_ENTITY, false, properties);
    }

    @Override
    public Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, SingularityBlockEntity singularity,
        @Nullable Direction side) {
        return singularity.swallowed();
    }
}
