package io.github.soryyyn.elsewhere.droneport;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import org.jspecify.annotations.Nullable;

/**
 * The port's wax: takes Molten Wax from any side and never gives it back out. Amounts are in droplets, like
 * every Create Fly fluid inventory; {@link #MB} droplets are one millibucket.
 */
public class WaxTank extends FluidTank implements SidedFluidInventory {
    public static final int MB = 81;
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public WaxTank(int capacity, Runnable onChanged) {
        super(capacity);
        this.onChanged = onChanged;
    }

    public static boolean isWax(FluidStack stack) {
        return !stack.isEmpty() && stack.getFluid().isSame(ElsewhereFluids.MOLTEN_WAX);
    }

    /** Whether {@code fluid} can go in: Molten Wax. */
    public boolean accepts(Fluid fluid) {
        return fluid.isSame(ElsewhereFluids.MOLTEN_WAX);
    }

    public int millibuckets() {
        return getFluid().getAmount() / MB;
    }

    public int capacityMillibuckets() {
        return getMaxAmountPerStack() / MB;
    }

    /** Fills up to {@code mb} millibuckets of wax; returns how many went in. */
    public int fill(int mb) {
        return fill(ElsewhereFluids.MOLTEN_WAX, mb);
    }

    /** Fills up to {@code mb} millibuckets of {@code fluid} if it is wax; returns how many went in. */
    public int fill(Fluid fluid, int mb) {
        return accepts(fluid) ? insert(new FluidStack(fluid, mb * MB)) / MB : 0;
    }

    /** Takes {@code mb} millibuckets out, if the tank holds that much. */
    public boolean drain(int mb) {
        FluidStack fluid = getFluid();
        int droplets = mb * MB;
        if (fluid.getAmount() < droplets)
            return false;
        setFluid(fluid.getAmount() == droplets ? FluidStack.EMPTY : fluid.copyWithAmount(fluid.getAmount() - droplets));
        onChanged.run();
        return true;
    }

    @Override
    public int[] getAvailableSlots(@Nullable Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canInsert(int slot, FluidStack stack, @Nullable Direction side) {
        return !stack.isEmpty() && accepts(stack.getFluid());
    }

    @Override
    public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return isWax(stack);
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
