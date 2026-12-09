package io.github.soryyyn.sticky.hive;

import com.zurrtum.create.AllFluids;
import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * The hive's honey: takes Create's honey from any side and never gives it back out. Amounts are in droplets, like
 * every Create Fly fluid inventory; {@link #MB} droplets are one millibucket.
 */
public class HoneyTank extends FluidTank implements SidedFluidInventory {
    public static final int MB = 81;
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public HoneyTank(int capacity, Runnable onChanged) {
        super(capacity);
        this.onChanged = onChanged;
    }

    public static boolean isHoney(FluidStack stack) {
        return !stack.isEmpty() && stack.getFluid().isSame(AllFluids.HONEY);
    }

    /** Whether {@code fluid} can go in: Create's honey. */
    public boolean accepts(Fluid fluid) {
        return fluid.isSame(AllFluids.HONEY);
    }

    public int millibuckets() {
        return getFluid().getAmount() / MB;
    }

    public int capacityMillibuckets() {
        return getMaxAmountPerStack() / MB;
    }

    /** Fills up to {@code mb} millibuckets of honey; returns how many went in. */
    public int fill(int mb) {
        return fill(AllFluids.HONEY, mb);
    }

    /** Fills up to {@code mb} millibuckets of {@code fluid} if it is honey; returns how many went in. */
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
        return isHoney(stack);
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
