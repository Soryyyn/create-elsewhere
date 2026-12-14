package io.github.soryyyn.elsewhere.gel;

import com.zurrtum.create.infrastructure.fluids.FluidItemInventoryWrapper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/**
 * A Gel Cube as Create's spout, item drain and fluid tanks see it: it takes and gives one bucket at a time, of one
 * fluid. Filling an Empty Gel Cube turns it into a Gel Cube; taking the last bucket pops the skin, and what is left is
 * its copper sheets ({@link GelCubes#popped()}).
 */
public class GelCubeFluidInventory extends FluidItemInventoryWrapper {
    private static final int BUCKET = GelContents.BUCKET;

    @Override
    public int getMaxAmountPerStack() {
        return GelContents.MAX_BUCKETS * BUCKET;
    }

    @Override
    public int getMaxAmount(FluidStack fluid) {
        return getMaxAmountPerStack();
    }

    private @Nullable GelContents contents() {
        return stack.is(ElsewhereItems.GEL_CUBE) ? stack.get(ElsewhereDataComponents.GEL_CONTENTS) : null;
    }

    private boolean accepts(FluidStack fluid) {
        if (fluid.isEmpty() || fluid.getFluid() == Fluids.EMPTY)
            return false;
        if (stack.is(ElsewhereItems.EMPTY_GEL_CUBE))
            return true;
        GelContents contents = contents();
        return contents != null && !contents.full() && contents.holds(fluid);
    }

    @Override
    public boolean canInsert() {
        if (stack.is(ElsewhereItems.EMPTY_GEL_CUBE))
            return true;
        GelContents contents = contents();
        return contents != null && !contents.full();
    }

    @Override
    public boolean canExtract() {
        return contents() != null;
    }

    /**
     * One bucket, though the cube may hold more: Create's item drain (and a fluid tank clicked with the cube) empties
     * what this offers in one go.
     */
    @Override
    public Stream<FluidStack> stream() {
        GelContents contents = contents();
        return contents == null ? Stream.empty() : Stream.of(contents.withBuckets(1).toStack());
    }

    @Override
    public FluidStack getStack() {
        GelContents contents = contents();
        return contents == null ? FluidStack.EMPTY : contents.toStack();
    }

    /** Whole buckets only: what is left over a bucket is lost (Create's spout, drain and tanks never leave any). */
    @Override
    public void setStack(FluidStack fluid) {
        int buckets = fluid.isEmpty() ? 0 : Math.min(fluid.getAmount() / BUCKET, GelContents.MAX_BUCKETS);
        stack = buckets == 0 ? GelCubes.popped() : GelCubes.filled(GelContents.of(fluid, buckets));
    }

    @Override
    public int count(FluidStack fluid) {
        GelContents contents = contents();
        return contents != null && contents.holds(fluid) ? contents.buckets() * BUCKET : 0;
    }

    @Override
    public int count(FluidStack fluid, int maxAmount) {
        return Math.min(count(fluid), maxAmount / BUCKET * BUCKET);
    }

    @Override
    public int countSpace(FluidStack fluid) {
        return accepts(fluid) ? BUCKET : 0;
    }

    @Override
    public int countSpace(FluidStack fluid, int maxAmount) {
        return maxAmount < BUCKET ? 0 : countSpace(fluid);
    }

    @Override
    public int insert(FluidStack fluid) {
        return insert(fluid, fluid.getAmount());
    }

    @Override
    public int insert(FluidStack fluid, int maxAmount) {
        if (maxAmount < BUCKET || fluid.getAmount() < BUCKET || !accepts(fluid))
            return 0;
        GelContents contents = contents();
        stack = GelCubes.filled(contents == null ? GelContents.of(fluid, 1) : contents.withBuckets(contents.buckets() + 1));
        return BUCKET;
    }

    @Override
    public boolean preciseInsert(FluidStack fluid) {
        return fluid.getAmount() == BUCKET && insert(fluid) == BUCKET;
    }

    @Override
    public boolean preciseInsert(FluidStack fluid, int maxAmount) {
        return maxAmount == BUCKET && insert(fluid, maxAmount) == BUCKET;
    }

    @Override
    public int extract(FluidStack fluid) {
        return extract(fluid, fluid.getAmount());
    }

    @Override
    public int extract(FluidStack fluid, int maxAmount) {
        GelContents contents = contents();
        if (maxAmount < BUCKET || contents == null || !contents.holds(fluid))
            return 0;
        stack = GelCubes.takeBucket(stack);
        return BUCKET;
    }

    // Create's defaults for these change a copy of the fluid when asked for less than all of it, so the cube would
    // keep what they report taken

    @Override
    public FluidStack extract(Predicate<FluidStack> predicate, int maxAmount) {
        GelContents contents = contents();
        if (maxAmount < BUCKET || contents == null || !predicate.test(contents.toStack()))
            return FluidStack.EMPTY;
        return extractAny(maxAmount);
    }

    @Override
    public FluidStack preciseExtract(Predicate<FluidStack> predicate, int maxAmount) {
        return maxAmount == BUCKET ? extract(predicate, maxAmount) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack extractAny(int maxAmount) {
        GelContents contents = contents();
        if (maxAmount < BUCKET || contents == null)
            return FluidStack.EMPTY;
        FluidStack taken = contents.withBuckets(1).toStack();
        stack = GelCubes.takeBucket(stack);
        return taken;
    }

    @Override
    public boolean preciseExtract(FluidStack fluid) {
        return fluid.getAmount() == BUCKET && extract(fluid) == BUCKET;
    }

    @Override
    public FluidStack removeStackWithAmount(int amount) {
        GelContents contents = contents();
        int buckets = contents == null ? 0 : Math.min(amount / BUCKET, contents.buckets());
        if (buckets == 0)
            return FluidStack.EMPTY;
        FluidStack taken = contents.withBuckets(buckets).toStack();
        stack = buckets == contents.buckets() ? GelCubes.popped() : GelCubes.filled(contents.withBuckets(
            contents.buckets() - buckets));
        return taken;
    }
}
