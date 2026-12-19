package io.github.soryyyn.elsewhere.fluid;

import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * What takes the liquid that comes out of a block on one side: the first block there, if that takes liquids.
 *
 * @param gap how many blocks of air are in between
 */
public record LiquidOutlet(FluidInventory tank, Direction side, int gap) {
    public static @Nullable LiquidOutlet of(Level level, BlockPos from, Direction facing, int blocks) {
        for (int gap = 0; gap < blocks; gap++) {
            BlockPos pos = from.relative(facing, gap + 1);
            if (!level.isLoaded(pos))
                return null;
            FluidInventory tank = FluidHelper.getFluidInventory(level, pos, facing.getOpposite());
            if (tank != null)
                return new LiquidOutlet(tank, facing.getOpposite(), gap);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
                return null;
        }
        return null;
    }

    /** How much of it went in. */
    public int pour(FluidStack liquid) {
        return tank.insert(liquid, liquid.getAmount(), side);
    }
}
