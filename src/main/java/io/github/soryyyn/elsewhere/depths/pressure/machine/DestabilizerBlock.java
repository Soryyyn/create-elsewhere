package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.content.processing.basin.BasinBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Pulls what lies in the Basin two blocks below it apart, with the strongest vacuum, under a hood that slams down on the Basin. */
public class DestabilizerBlock extends Block implements IBE<DestabilizerBlockEntity> {
    public DestabilizerBlock(Properties properties) {
        super(properties);
    }

    /** Its hood needs the gap, as Create's Mechanical Mixer does. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !BasinBlock.isBasin(level, pos.below());
    }

    @Override
    public Class<DestabilizerBlockEntity> getBlockEntityClass() {
        return DestabilizerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DestabilizerBlockEntity> getBlockEntityType() {
        return PressureMachines.DESTABILIZER_ENTITY;
    }
}
