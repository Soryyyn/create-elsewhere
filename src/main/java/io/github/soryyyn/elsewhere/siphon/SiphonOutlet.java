package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * What takes the liquid a Gloam Siphon pours out: the first block its spout points at, if that takes liquids.
 *
 * @param gap how many blocks of air are in between
 */
record SiphonOutlet(FluidInventory tank, Direction side, int gap) {
    static @Nullable SiphonOutlet of(Level level, BlockPos siphon, Direction facing) {
        for (int gap = 0; gap < ElsewhereConfig.SIPHON_POUR_BLOCKS; gap++) {
            BlockPos pos = siphon.relative(facing, gap + 1);
            if (!level.isLoaded(pos))
                return null;
            FluidInventory tank = FluidHelper.getFluidInventory(level, pos, facing.getOpposite());
            if (tank != null)
                return new SiphonOutlet(tank, facing.getOpposite(), gap);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
                return null;
        }
        return null;
    }

    int pour(FluidStack liquid) {
        return tank.insert(liquid, liquid.getAmount(), side);
    }
}
