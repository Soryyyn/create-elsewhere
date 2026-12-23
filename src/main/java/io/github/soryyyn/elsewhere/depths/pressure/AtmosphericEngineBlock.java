package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Turns the pressure of the holder at its back (a lung, receiver or condenser) into rotation, out of its front. */
public class AtmosphericEngineBlock extends DirectionalKineticBlock implements IBE<AtmosphericEngineBlockEntity> {
    public AtmosphericEngineBlock(Properties properties) {
        super(properties);
    }

    /** With the holder it was put on at its back, else on a shaft beside it, unless sneaking. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        Direction side = context.getClickedFace();
        if (!sneaking && PressureHolder.at(context.getLevel(), context.getClickedPos().relative(side.getOpposite()), side) != null)
            return defaultBlockState().setValue(FACING, side);
        Direction preferred = getPreferredFacing(context);
        if (sneaking || preferred == null)
            return super.getStateForPlacement(context);
        return defaultBlockState().setValue(FACING, preferred);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public Class<AtmosphericEngineBlockEntity> getBlockEntityClass() {
        return AtmosphericEngineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends AtmosphericEngineBlockEntity> getBlockEntityType() {
        return PressureBlocks.ATMOSPHERIC_ENGINE_ENTITY;
    }
}
