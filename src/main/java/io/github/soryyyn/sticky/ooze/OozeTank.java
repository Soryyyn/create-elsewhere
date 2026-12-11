package io.github.soryyyn.sticky.ooze;

import io.github.soryyyn.sticky.hive.HoneyTank;
import io.github.soryyyn.sticky.honey.StickyFluids;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.world.level.material.Fluid;

/** A Cloning Chamber's Mysterious Ooze: piped in from any side, never out (a {@link HoneyTank} for ooze). */
public class OozeTank extends HoneyTank {
    public OozeTank(int capacity, Runnable onChanged) {
        super(capacity, onChanged);
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return fluid.isSame(StickyFluids.MYSTERIOUS_OOZE);
    }

    @Override
    public int fill(int mb) {
        return fill(StickyFluids.MYSTERIOUS_OOZE, mb);
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return !stack.isEmpty() && accepts(stack.getFluid());
    }
}
