package io.github.soryyyn.elsewhere.abyssal;

import com.zurrtum.create.catnip.data.Iterate;
import com.zurrtum.create.content.fluids.pipes.FluidPipeBlock;
import com.zurrtum.create.content.kinetics.base.HorizontalKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A strengthened Hose Pulley that lowers its hose into the void under the End and draws Gloam from it (see
 * {@link AbyssalPulleyBlockEntity}). Shaped like a Hose Pulley: the shaft goes in on one side, the pipe comes out of
 * the opposite one.
 */
public class AbyssalPulleyBlock extends HorizontalKineticBlock implements IBE<AbyssalPulleyBlockEntity>,
    FluidInventoryProvider<AbyssalPulleyBlockEntity> {
    public AbyssalPulleyBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getClockWise().getAxis();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction preferred = getPreferredHorizontalFacing(context);
        return defaultBlockState().setValue(HORIZONTAL_FACING,
            preferred != null ? preferred.getCounterClockWise() : context.getHorizontalDirection().getOpposite());
    }

    /** Like the Hose Pulley: turned so its pipe side faces a pipe next to it, if there is exactly one. */
    @Override
    public @Nullable Direction getPreferredHorizontalFacing(BlockPlaceContext context) {
        Direction fromParent = super.getPreferredHorizontalFacing(context);
        if (fromParent != null)
            return fromParent;
        Direction preferred = null;
        for (Direction facing : Iterate.horizontalDirections) {
            BlockPos pos = context.getClickedPos().relative(facing);
            if (FluidPipeBlock.canConnectTo(context.getLevel(), pos, context.getLevel().getBlockState(pos), facing)) {
                if (preferred != null && preferred.getAxis() != facing.getAxis())
                    return null;
                preferred = facing;
            }
        }
        return preferred == null ? null : preferred.getOpposite();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return state.getValue(HORIZONTAL_FACING).getClockWise() == face;
    }

    /** The side a pipe joins, opposite the shaft. */
    public static boolean hasPipeTowards(BlockState state, @Nullable Direction face) {
        return state.getValue(HORIZONTAL_FACING).getCounterClockWise() == face;
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        AbyssalPulleyBlockEntity pulley, @Nullable Direction side) {
        return side == null || hasPipeTowards(state, side) ? pulley.tank() : null;
    }

    @Override
    public Class<AbyssalPulleyBlockEntity> getBlockEntityClass() {
        return AbyssalPulleyBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends AbyssalPulleyBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.ABYSSAL_PULLEY;
    }
}
