package io.github.soryyyn.elsewhere.ooze;

import io.github.soryyyn.elsewhere.droneport.WaxTank;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.world.level.material.Fluid;

/** A Cloning Chamber's Mysterious Ooze: piped in from the top, never out (a {@link WaxTank} for ooze). */
public class OozeTank extends WaxTank {
    public OozeTank(int capacity, Runnable onChanged) {
        super(capacity, onChanged);
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return fluid.isSame(ElsewhereFluids.MYSTERIOUS_OOZE);
    }

    @Override
    public int fill(int mb) {
        return fill(ElsewhereFluids.MYSTERIOUS_OOZE, mb);
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return !stack.isEmpty() && accepts(stack.getFluid());
    }
}
