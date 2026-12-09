package io.github.soryyyn.sticky.magma;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.sticky.honey.StickyFluids;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * A Magma Burner's Liquid Magma, piped in from any side: it burns 100 mB for as long as a magma cream. Amounts are in
 * droplets, 81 a millibucket.
 */
public class MagmaTank extends FluidTank implements SidedFluidInventory {
    public static final int MB = 81;
    /** It holds 1000 mB. */
    public static final int CAPACITY = 1000 * MB;
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public MagmaTank(Runnable onChanged) {
        super(CAPACITY);
        this.onChanged = onChanged;
    }

    public static boolean isMagma(FluidStack stack) {
        return !stack.isEmpty() && stack.getFluid().isSame(StickyFluids.LIQUID_MAGMA);
    }

    public int millibuckets() {
        return getFluid().getAmount() / MB;
    }

    /** Takes {@code droplets} out, if the tank holds that much. */
    public boolean drain(int droplets) {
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
        return isMagma(stack);
    }

    @Override
    public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return isMagma(stack);
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
