package io.github.soryyyn.elsewhere.depths.pressure.bottle;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Hangs two blocks above a belt or Depot, at the end of a Vacuum Line, and grips the Vacuum Bottles that come by below. */
public class VacuumCouplerBlock extends Block implements IBE<VacuumCouplerBlockEntity>, IWrenchable {
    public VacuumCouplerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof VacuumCouplerBlockEntity coupler)
            coupler.lookAgain();
        return state;
    }

    @Override
    public Class<VacuumCouplerBlockEntity> getBlockEntityClass() {
        return VacuumCouplerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VacuumCouplerBlockEntity> getBlockEntityType() {
        return PressureBlocks.VACUUM_COUPLER_ENTITY;
    }
}
