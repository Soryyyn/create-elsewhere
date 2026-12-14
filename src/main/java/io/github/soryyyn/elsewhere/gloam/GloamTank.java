package io.github.soryyyn.elsewhere.gloam;

import io.github.soryyyn.elsewhere.droneport.WaxTank;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.world.level.material.Fluid;

/** A Cloning Chamber's Gloam: piped in from the top, never out (a {@link WaxTank} for gloam). */
public class GloamTank extends WaxTank {
    public GloamTank(int capacity, Runnable onChanged) {
        super(capacity, onChanged);
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return fluid.isSame(ElsewhereFluids.GLOAM);
    }

    @Override
    public int fill(int mb) {
        return fill(ElsewhereFluids.GLOAM, mb);
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return !stack.isEmpty() && accepts(stack.getFluid());
    }
}
