package io.github.soryyyn.elsewhere.abyssal;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * The Abyssal Pulley's own tank: Gloam drawn from the void waits here until a pump pulls it out through the pipe
 * side. Nothing goes in from outside. Amounts are in droplets ({@link GloamTank#MB} to a millibucket).
 */
public class AbyssalTank extends FluidTank implements SidedFluidInventory {
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public AbyssalTank(int capacityMb, Runnable onChanged) {
        super(capacityMb * GloamTank.MB);
        this.onChanged = onChanged;
    }

    public int millibuckets() {
        return getFluid().getAmount() / GloamTank.MB;
    }

    public boolean isFull() {
        return getFluid().getAmount() >= getMaxAmountPerStack();
    }

    /** Adds up to {@code droplets} of Gloam; returns how many went in. */
    public int draw(int droplets) {
        int room = getMaxAmountPerStack() - getFluid().getAmount();
        int amount = Math.min(room, droplets);
        if (amount <= 0)
            return 0;
        setFluid(getFluid().isEmpty() ? new FluidStack(ElsewhereFluids.GLOAM, amount)
            : getFluid().copyWithAmount(getFluid().getAmount() + amount));
        onChanged.run();
        return amount;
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
        return !stack.isEmpty() && stack.getFluid().isSame(ElsewhereFluids.GLOAM);
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
