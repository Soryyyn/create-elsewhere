package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * The Unstable Matter a Bell Jar boils its pearls into. Only the jar puts it in; pipes, pumps and buckets take it out.
 * Amounts are in droplets ({@link UnstableMatterTank#MB} to a millibucket).
 */
public class BellJarMatter extends FluidTank implements SidedFluidInventory {
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public BellJarMatter(int capacity, Runnable onChanged) {
        super(capacity);
        this.onChanged = onChanged;
    }

    public int millibuckets() {
        return getFluid().getAmount() / UnstableMatterTank.MB;
    }

    /** How many more millibuckets fit. */
    public int room() {
        return (getMaxAmountPerStack() - getFluid().getAmount()) / UnstableMatterTank.MB;
    }

    /** Adds so many millibuckets of Unstable Matter, as far as they fit. */
    public void add(int mb) {
        int droplets = Math.min(getMaxAmountPerStack(), getFluid().getAmount() + mb * UnstableMatterTank.MB);
        setFluid(new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, droplets));
        onChanged.run();
    }

    /** Takes so many millibuckets out, if it holds that much. */
    public boolean take(int mb) {
        int droplets = mb * UnstableMatterTank.MB;
        FluidStack fluid = getFluid();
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
        return false;
    }

    @Override
    public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
        return true;
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return !stack.isEmpty() && UnstableMatterTank.accepts(stack.getFluid());
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
