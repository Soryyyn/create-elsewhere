package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * What an Ooze Well has pumped up, 1000 mB at most: pumps and pipes take it out from any side, nothing goes in. Amounts
 * are in droplets, {@link #MB} a millibucket.
 */
public class OozeTank extends FluidTank implements SidedFluidInventory {
    public static final int MB = 81;
    public static final int CAPACITY = 1000 * MB;
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public OozeTank(Runnable onChanged) {
        super(CAPACITY);
        this.onChanged = onChanged;
    }

    public int millibuckets() {
        return getFluid().getAmount() / MB;
    }

    /** Pumps up to {@code droplets} of {@code fluid}, as much as there is room for; nothing if it holds another fluid. */
    public void pump(Fluid fluid, int droplets) {
        FluidStack held = getFluid();
        if (!held.isEmpty() && !held.getFluid().isSame(fluid))
            return;
        int amount = Math.min(CAPACITY, held.getAmount() + droplets);
        if (amount == held.getAmount())
            return;
        setFluid(new FluidStack(fluid, amount));
        onChanged.run();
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
    public void markDirty() {
        onChanged.run();
    }
}
