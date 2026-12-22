package io.github.soryyyn.elsewhere.unstablematter;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * The Cloning Chamber's Unstable Matter: the tank takes it in and never gives it back out. Which sides take it is up to the block
 * (the chamber only exposes it on top, see ElsewhereTransfers).
 * Amounts are in droplets, like every Create Fly fluid inventory; {@link #MB} droplets are one millibucket.
 */
public class UnstableMatterTank extends FluidTank implements SidedFluidInventory {
    public static final int MB = 81;
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public UnstableMatterTank(int capacity, Runnable onChanged) {
        super(capacity);
        this.onChanged = onChanged;
    }

    /** Whether {@code fluid} can go in: Unstable Matter. */
    public static boolean accepts(Fluid fluid) {
        return fluid.isSame(ElsewhereFluids.UNSTABLE_MATTER);
    }

    public int millibuckets() {
        return getFluid().getAmount() / MB;
    }

    /** Fills up to {@code mb} millibuckets of Unstable Matter; returns how many went in. */
    public int fill(int mb) {
        return fill(ElsewhereFluids.UNSTABLE_MATTER, mb);
    }

    /** Fills up to {@code mb} millibuckets of {@code fluid} if it is Unstable Matter; returns how many went in. */
    public int fill(Fluid fluid, int mb) {
        return accepts(fluid) ? insert(new FluidStack(fluid, mb * MB)) / MB : 0;
    }

    /** Whether {@code held} is a Bucket of Unstable Matter. */
    public static boolean holdsBucket(ItemStack held) {
        return held.is(ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER);
    }

    /** Empties the Bucket of Unstable Matter the player holds. */
    public static void emptyBucket(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack held) {
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET)));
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
        return isValid(slot, stack);
    }

    @Override
    public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean isValid(int slot, FluidStack stack) {
        return !stack.isEmpty() && accepts(stack.getFluid());
    }

    @Override
    public void markDirty() {
        onChanged.run();
    }
}
