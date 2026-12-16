package io.github.soryyyn.elsewhere.gloam;

import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gel.GelCubes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * A tank of Gloam that takes it in and never gives it back out: the Droneport's fuel and the Cloning Chamber's
 * Gloam. Which sides take it is up to the block (the chamber only exposes it on top, see ElsewhereTransfers).
 * Amounts are in droplets, like every Create Fly fluid inventory; {@link #MB} droplets are one millibucket.
 */
public class GloamTank extends FluidTank implements SidedFluidInventory {
    public static final int MB = 81;
    private static final int BUCKET_MB = 1000;
    private static final int[] SLOTS = {0};
    private final Runnable onChanged;

    public GloamTank(int capacity, Runnable onChanged) {
        super(capacity);
        this.onChanged = onChanged;
    }

    /** Whether {@code fluid} can go in: Gloam. */
    public static boolean accepts(Fluid fluid) {
        return fluid.isSame(ElsewhereFluids.GLOAM);
    }

    public int millibuckets() {
        return getFluid().getAmount() / MB;
    }

    public int capacityMillibuckets() {
        return getMaxAmountPerStack() / MB;
    }

    /** Fills up to {@code mb} millibuckets of Gloam; returns how many went in. */
    public int fill(int mb) {
        return fill(ElsewhereFluids.GLOAM, mb);
    }

    /** Fills up to {@code mb} millibuckets of {@code fluid} if it is Gloam; returns how many went in. */
    public int fill(Fluid fluid, int mb) {
        return accepts(fluid) ? insert(new FluidStack(fluid, mb * MB)) / MB : 0;
    }

    /** A Gloam bucket or a Gel Cube of Gloam gives the tank at {@code pos} a bucket; PASS for any other item. */
    public InteractionResult useItem(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack held) {
        if (!holdsBucket(held))
            return InteractionResult.PASS;
        if (capacityMillibuckets() - millibuckets() < BUCKET_MB)
            return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            fill(BUCKET_MB);
            emptyBucket(level, pos, player, hand, held);
        }
        return InteractionResult.SUCCESS;
    }

    /** Whether {@code held} is a Gloam bucket or a Gel Cube of Gloam. */
    public static boolean holdsBucket(ItemStack held) {
        return held.is(ElsewhereFluids.GLOAM_BUCKET) || GelCubes.holds(held, ElsewhereFluids.GLOAM);
    }

    /** Takes a bucket of Gloam out of what the player holds, if it {@link #holdsBucket}. */
    public static void emptyBucket(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack held) {
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player,
            held.is(ElsewhereFluids.GLOAM_BUCKET) ? new ItemStack(Items.BUCKET) : GelCubes.takeBucket(held)));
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
