package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * What a Gloam Siphon holds: one liquid of any kind. Pipes fill it through the entry while it sends and empty it through
 * the exit while it receives. Amounts are in droplets ({@link GloamTank#MB} to a millibucket).
 */
public class SiphonTank extends FluidTank implements SidedFluidInventory {
    private static final int[] SLOTS = {0};
    private final GloamSiphonBlockEntity siphon;

    SiphonTank(GloamSiphonBlockEntity siphon) {
        super(ElsewhereConfig.SIPHON_MB * GloamTank.MB);
        this.siphon = siphon;
    }

    public int millibuckets() {
        return amount() / GloamTank.MB;
    }

    int amount() {
        return getFluid().getAmount();
    }

    boolean holdsOther(FluidStack stack) {
        return !isEmpty() && !matches(getFluid(), stack);
    }

    /** Adds up to {@code most} of a liquid; returns how much went in. */
    int fill(FluidStack stack, int most) {
        int went = holdsOther(stack) ? 0 : Math.min(most, getMaxAmountPerStack() - amount());
        if (went <= 0)
            return 0;
        setFluid(stack.copyWithAmount(amount() + went));
        markDirty();
        return went;
    }

    /** {@code amount} of what it holds, as a stack for another inventory. It stays in here. */
    FluidStack portion(int amount) {
        return onExtract(getFluid().copyWithAmount(amount));
    }

    void drain(int amount) {
        setFluid(amount >= amount() ? FluidStack.EMPTY : getFluid().copyWithAmount(amount() - amount));
        markDirty();
    }

    @Override
    public int[] getAvailableSlots(@Nullable Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canInsert(int slot, FluidStack stack, @Nullable Direction side) {
        return siphon.sends() && side == siphon.facing().getOpposite() && siphon.allows(stack);
    }

    @Override
    public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
        return siphon.receives() && side == siphon.facing();
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return !stack.isEmpty();
    }

    @Override
    public void markDirty() {
        siphon.contentsChanged();
    }
}
