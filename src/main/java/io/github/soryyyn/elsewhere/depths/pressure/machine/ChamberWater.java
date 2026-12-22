package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/**
 * The water a Crystallization Chamber's crystal grows in. It goes in by bucket and through Create's pipes and never comes out.
 * Amounts are in droplets ({@link UnstableMatterTank#MB} to a millibucket).
 */
public class ChamberWater extends FluidTank implements SidedFluidInventory {
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public ChamberWater(int capacity, Runnable onChanged) {
        super(capacity);
        this.onChanged = onChanged;
    }

    public int millibuckets() {
        return getFluid().getAmount() / UnstableMatterTank.MB;
    }

    /** Fills up to so many millibuckets of water, and says how many went in. */
    public int fill(int mb) {
        return insert(new FluidStack(Fluids.WATER, mb * UnstableMatterTank.MB)) / UnstableMatterTank.MB;
    }

    /** Lets it hold as much as the pillar it is in, and spills what no longer fits. */
    public void resize(int mb) {
        int droplets = mb * UnstableMatterTank.MB;
        setCapacity(droplets);
        if (getFluid().getAmount() > droplets)
            setFluid(getFluid().copyWithAmount(droplets));
    }

    @Override
    public int[] getAvailableSlots(@Nullable Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canInsert(int slot, FluidStack stack, @Nullable Direction side) {
        return isValid(slot, stack);
    }

    @Override
    public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return !stack.isEmpty() && stack.getFluid().isSame(Fluids.WATER);
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
