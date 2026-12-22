package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class VeinBlockEntity extends KineticBlockEntity {
    public VeinBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.VEIN_ENTITY, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        boolean beating = getSpeed() != 0;
        if (!level.isClientSide() && getBlockState().getValue(VeinBlock.BEATING) != beating)
            level.setBlock(worldPosition, getBlockState().setValue(VeinBlock.BEATING, beating), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Override
    public boolean isNoisy() {
        return false;
    }
}
