package io.github.soryyyn.sticky.hive;

import com.zurrtum.create.AllFluids;
import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.sticky.honey.StickyFluids;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * The hive's honey: takes Create's honey or Royal Jelly (one at a time) from any side and never gives it back out. Amounts are in droplets, like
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

    /** Honey or Royal Jelly: what bees fly on. */
    public static boolean isFuel(FluidStack stack) {
        return isHoney(stack) || !stack.isEmpty() && StickyFluids.isRoyalJelly(stack.getFluid());
    }

    /** The tank holds Royal Jelly: bees fly 1.5 times as fast. */
    public boolean royalJelly() {
        return !getFluid().isEmpty() && StickyFluids.isRoyalJelly(getFluid().getFluid());
    }

    /** Whether {@code fluid} can go in now: honey or jelly, and the same as what is in the tank already. */
    public boolean accepts(Fluid fluid) {
        return (fluid.isSame(AllFluids.HONEY) || StickyFluids.isRoyalJelly(fluid))
            && (getFluid().isEmpty() || getFluid().getFluid().isSame(fluid));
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

    /** Fills up to {@code mb} millibuckets of {@code fluid} (honey or Royal Jelly); returns how many went in. */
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
        return isFuel(stack);
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
